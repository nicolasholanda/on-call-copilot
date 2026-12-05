package com.nicolas.oncall.ai.tools;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.nicolas.oncall.incident.IncidentRegistry;
import com.nicolas.oncall.payment.PaymentServiceClient;
import com.nicolas.oncall.slack.SlackNotifier;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;

@Component
public class OnCallTools {

    private final IncidentRegistry registry;
    private final SlackNotifier slack;
    private final PaymentServiceClient paymentService;
    private final String onCallUserId;

    public OnCallTools(IncidentRegistry registry, SlackNotifier slack, PaymentServiceClient paymentService,
                       @Value("${slack.on-call-user-id}") String onCallUserId) {
        this.registry = registry;
        this.slack = slack;
        this.paymentService = paymentService;
        this.onCallUserId = onCallUserId;
    }

    @Tool("Pages the human on-call engineer in the incident thread. Use it when no runbook covers the problem or when a remediation did not work.")
    public String escalateToOnCall(@ToolMemoryId String incidentId, @P("Short reason for escalating") String reason) {
        String mention = onCallUserId.isBlank() ? "@on-call" : "<@" + onCallUserId + ">";
        registry.find(incidentId).ifPresent(incident ->
                slack.post(incident.getThreadTs(), "📟 **Paging on-call** " + mention + "\n\n" + reason));
        return "On-call engineer paged.";
    }

    @Tool("Returns the current health status of payment-service (OK, DEGRADED or DOWN).")
    public String getServiceStatus() {
        return paymentService.status();
    }
}
