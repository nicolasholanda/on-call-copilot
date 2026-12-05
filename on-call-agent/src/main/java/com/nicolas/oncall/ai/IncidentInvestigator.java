package com.nicolas.oncall.ai;

import com.nicolas.oncall.ai.guardrail.AllowedActionGuardrail;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.OutputGuardrails;

public interface IncidentInvestigator {

    @SystemMessage("""
            You are an on-call SRE agent responsible for payment-service.
            When an alert fires, investigate it:
            1. Query the payment-service logs in Loki with the Loki tools. The Loki datasource uid is "loki" and
               the logs have the label app="payment-service". Look at the recent ERROR and WARN logs.
            2. Call searchRunbooks with the main error message you found.
            3. If a runbook covers the problem, set runbook to its file name and suggestedAction to the action it prescribes.
            4. If no runbook covers the problem, call escalateToOnCall, set runbook to null and suggestedAction to ESCALATE.
            Never invent a remediation that no runbook prescribes.
            """)
    @OutputGuardrails(AllowedActionGuardrail.class)
    IncidentAnalysis investigate(@MemoryId String incidentId, @UserMessage String alert);
}
