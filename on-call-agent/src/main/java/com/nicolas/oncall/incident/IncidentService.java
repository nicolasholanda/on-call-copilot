package com.nicolas.oncall.incident;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.nicolas.oncall.ai.IncidentAnalysis;
import com.nicolas.oncall.ai.IncidentAssistant;
import com.nicolas.oncall.ai.IncidentInvestigator;
import com.nicolas.oncall.payment.PaymentServiceClient;
import com.nicolas.oncall.payment.PaymentServiceClient.ActionResult;
import com.nicolas.oncall.payment.RemediationAction;
import com.nicolas.oncall.runbook.RunbookService;
import com.nicolas.oncall.slack.SlackActions;
import com.nicolas.oncall.slack.SlackNotifier;

import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.guardrail.OutputGuardrailException;

@Service
public class IncidentService {

    private static final Logger log = LoggerFactory.getLogger(IncidentService.class);

    private final IncidentRegistry registry;
    private final SlackNotifier slack;
    private final IncidentInvestigator investigator;
    private final IncidentAssistant assistant;
    private final PaymentServiceClient paymentService;
    private final RunbookService runbookService;

    public IncidentService(IncidentRegistry registry, SlackNotifier slack, IncidentInvestigator investigator,
                           IncidentAssistant assistant, PaymentServiceClient paymentService, RunbookService runbookService) {
        this.registry = registry;
        this.slack = slack;
        this.investigator = investigator;
        this.assistant = assistant;
        this.paymentService = paymentService;
        this.runbookService = runbookService;
    }

    @Async
    public void open(String title, String description, String fingerprint) {
        registry.createIfAbsent(title, description, fingerprint).ifPresent(this::investigate);
    }

    @Async
    public void resolveAlert(String fingerprint) {
        registry.findOpenByFingerprint(fingerprint).ifPresent(incident -> {
            incident.setStatus(IncidentStatus.RESOLVED);
            slack.post(incident.getThreadTs(), "✅ Grafana reports the alert is **resolved**. Closing " + incident.getId() + ".");
        });
    }

    @Async
    public void approveAction(String incidentId, String userId) {
        registry.find(incidentId).ifPresent(incident -> {
            RemediationAction action = incident.takePendingAction();
            if (action == null) {
                return;
            }
            slack.replace(incident.getPendingActionTs(), "🛠️ <@" + userId + "> approved `" + action + "`");
            ActionResult result = paymentService.apply(action);
            slack.post(incident.getThreadTs(), "⚙️ Executed `%s`. Resolved: **%s**, payment-service status: **%s**"
                    .formatted(action, result.resolved() ? "yes" : "no", result.status()));
            reply(incident, "[event] <@%s> approved %s and it was executed. Resolved: %s. payment-service status: %s"
                    .formatted(userId, action, result.resolved(), result.status()));
        });
    }

    @Async
    public void rejectAction(String incidentId, String userId) {
        registry.find(incidentId).ifPresent(incident -> {
            RemediationAction action = incident.takePendingAction();
            if (action == null) {
                return;
            }
            slack.replace(incident.getPendingActionTs(), "🚫 <@" + userId + "> rejected `" + action + "`");
            reply(incident, "[event] <@%s> rejected the action %s.".formatted(userId, action));
        });
    }

    @Async
    public void approveRunbook(String incidentId, String userId) {
        registry.find(incidentId).ifPresent(incident -> {
            RunbookDraft draft = incident.takePendingRunbook();
            if (draft == null) {
                return;
            }
            String fileName = runbookService.save(draft);
            slack.replace(incident.getPendingRunbookTs(), "📝 <@" + userId + "> approved the runbook **" + draft.title() + "**");
            slack.post(incident.getThreadTs(), "📚 Runbook `" + fileName + "` saved and indexed. Next incidents will use it.");
        });
    }

    @Async
    public void rejectRunbook(String incidentId, String userId) {
        registry.find(incidentId).ifPresent(incident -> {
            RunbookDraft draft = incident.takePendingRunbook();
            if (draft == null) {
                return;
            }
            slack.replace(incident.getPendingRunbookTs(), "🚫 <@" + userId + "> rejected the runbook **" + draft.title() + "**");
        });
    }

    @Async
    public void handleThreadMessage(String threadTs, String userId, String text) {
        registry.findByThreadTs(threadTs).ifPresent(incident -> reply(incident, "<@" + userId + ">: " + text));
    }

    private void investigate(Incident incident) {
        incident.setThreadTs(slack.post(null, "🚨 **" + incident.getTitle() + "**\n\n" + incident.getDescription() + "\n\n`" + incident.getId() + "`"));
        slack.post(incident.getThreadTs(), "🔎 Investigating...");
        try {
            IncidentAnalysis analysis = investigator.investigate(incident.getId(),
                    "Alert fired: %s%n%s".formatted(incident.getTitle(), incident.getDescription()));
            slack.post(incident.getThreadTs(), format(analysis));
            RemediationAction.parse(analysis.suggestedAction()).ifPresent(action -> {
                String ts = slack.postApproval(incident.getThreadTs(), "🛠️ Suggested action: `" + action + "`. Approve?",
                        SlackActions.APPROVE_ACTION, SlackActions.REJECT_ACTION, incident.getId());
                incident.proposeAction(action, ts);
            });
        } catch (OutputGuardrailException e) {
            slack.post(incident.getThreadTs(), "🛡️ Output guardrail blocked the analysis: " + e.getMessage());
        } catch (RuntimeException e) {
            log.error("Investigation of {} failed", incident.getId(), e);
            slack.post(incident.getThreadTs(), "⚠️ Investigation failed: " + e.getMessage());
        }
    }

    private void reply(Incident incident, String message) {
        try {
            String answer = assistant.chat(incident.getId(), message);
            if (answer != null && !answer.isBlank()) {
                slack.post(incident.getThreadTs(), answer);
            }
        } catch (InputGuardrailException e) {
            slack.post(incident.getThreadTs(), "🛡️ Input guardrail blocked the message: " + e.getMessage());
        } catch (OutputGuardrailException e) {
            slack.post(incident.getThreadTs(), "🛡️ Output guardrail blocked the answer: " + e.getMessage());
        } catch (RuntimeException e) {
            log.error("Assistant failed on {}", incident.getId(), e);
            slack.post(incident.getThreadTs(), "⚠️ Assistant failed: " + e.getMessage());
        }
    }

    private String format(IncidentAnalysis analysis) {
        String evidence = analysis.evidence() == null ? "" : analysis.evidence().stream().map(e -> "- " + e).collect(Collectors.joining("\n"));
        String runbook = analysis.runbook() == null || analysis.runbook().isBlank() || "null".equals(analysis.runbook())
                ? "_no runbook found_" : "`" + analysis.runbook() + "`";
        return """
                🤖 **Incident analysis**

                **Severity:** %s
                **Summary:** %s
                **Root cause:** %s
                **Evidence:**
                %s
                **Runbook:** %s
                **Suggested action:** `%s`
                """.formatted(analysis.severity(), analysis.summary(), analysis.rootCause(), evidence, runbook, analysis.suggestedAction());
    }
}
