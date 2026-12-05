package com.nicolas.oncall.ai;

import com.nicolas.oncall.ai.guardrail.DestructiveCommandGuardrail;
import com.nicolas.oncall.ai.guardrail.PromptInjectionGuardrail;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.guardrail.OutputGuardrails;

public interface IncidentAssistant {

    @SystemMessage("""
            You are an on-call SRE agent responsible for payment-service, talking in a Slack incident thread.
            Messages from humans start with their Slack mention. Messages starting with [event] are system events.
            Keep answers short and in markdown.
            You can query logs in Loki (datasource uid "loki", label app="payment-service"), search runbooks and check the service status.
            To fix the incident, call proposeRemediation. A human must approve it, so never say an action was executed
            until you receive an [event] confirming it.
            When an incident is resolved with a fix that no runbook covered, offer to document it and call proposeRunbook
            with a complete runbook so the next incident can be solved without escalation.
            """)
    @InputGuardrails(PromptInjectionGuardrail.class)
    @OutputGuardrails(DestructiveCommandGuardrail.class)
    String chat(@MemoryId String incidentId, @UserMessage String message);
}
