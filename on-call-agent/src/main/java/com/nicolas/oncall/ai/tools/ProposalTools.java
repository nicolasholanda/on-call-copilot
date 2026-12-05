package com.nicolas.oncall.ai.tools;

import java.util.Arrays;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.nicolas.oncall.incident.Incident;
import com.nicolas.oncall.incident.IncidentRegistry;
import com.nicolas.oncall.incident.RunbookDraft;
import com.nicolas.oncall.payment.RemediationAction;
import com.nicolas.oncall.slack.SlackActions;
import com.nicolas.oncall.slack.SlackNotifier;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;

@Component
public class ProposalTools {

    private final IncidentRegistry registry;
    private final SlackNotifier slack;

    public ProposalTools(IncidentRegistry registry, SlackNotifier slack) {
        this.registry = registry;
        this.slack = slack;
    }

    @Tool("Proposes a remediation action to the humans in the thread. It is only executed after a human approves it. Allowed actions: INCREASE_DB_POOL, ENABLE_FRAUD_FALLBACK, SCALE_OUT.")
    public String proposeRemediation(@ToolMemoryId String incidentId, @P("One of the allowed actions") String action) {
        Optional<RemediationAction> remediation = RemediationAction.parse(action);
        if (remediation.isEmpty()) {
            return "Action " + action + " is not allowed. Allowed actions: " + Arrays.toString(RemediationAction.values());
        }
        Incident incident = registry.find(incidentId).orElseThrow();
        String ts = slack.postApproval(incident.getThreadTs(), "🛠️ Proposed action: `" + remediation.get() + "`. Approve?",
                SlackActions.APPROVE_ACTION, SlackActions.REJECT_ACTION, incidentId);
        incident.proposeAction(remediation.get(), ts);
        return "Proposal posted. Waiting for human approval, it has NOT been executed yet.";
    }

    @Tool("Proposes a new or updated runbook to the humans in the thread, so future incidents can be solved without escalation. It is only saved after a human approves it.")
    public String proposeRunbook(@ToolMemoryId String incidentId,
                                 @P("Short runbook title, for example 'payment-service fraud-api outage'") String title,
                                 @P("Full runbook in markdown with the sections: Symptoms, Root cause, Diagnosis, Remediation (naming the action), Verification") String markdown) {
        Incident incident = registry.find(incidentId).orElseThrow();
        String ts = slack.postApproval(incident.getThreadTs(), "📝 **Proposed runbook: " + title + "**\n\n" + markdown,
                SlackActions.APPROVE_RUNBOOK, SlackActions.REJECT_RUNBOOK, incidentId);
        incident.proposeRunbook(new RunbookDraft(title, markdown), ts);
        return "Runbook draft posted. Waiting for human approval.";
    }
}
