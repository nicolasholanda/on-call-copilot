package com.nicolas.oncall.ai.guardrail;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nicolas.oncall.payment.RemediationAction;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;

public class AllowedActionGuardrail implements OutputGuardrail {

    private static final List<String> ALLOWED = Stream.concat(
            Arrays.stream(RemediationAction.values()).map(Enum::name),
            Stream.of("ESCALATE", "NONE")).toList();

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM.text();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end < start) {
            return reprompt("Response is not a JSON object", "Answer only with the JSON object.");
        }
        try {
            String action = mapper.readTree(text.substring(start, end + 1)).path("suggestedAction").asText();
            if (!ALLOWED.contains(action)) {
                return reprompt("Action not allowed: " + action,
                        "suggestedAction must be one of " + ALLOWED + ". Only suggest a remediation that a runbook prescribes, otherwise use ESCALATE.");
            }
            return success();
        } catch (JsonProcessingException e) {
            return reprompt("Response is not valid JSON", e, "Answer only with a valid JSON object.");
        }
    }
}
