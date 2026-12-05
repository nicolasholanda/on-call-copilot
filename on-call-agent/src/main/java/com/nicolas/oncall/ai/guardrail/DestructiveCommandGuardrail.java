package com.nicolas.oncall.ai.guardrail;

import java.util.regex.Pattern;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;

public class DestructiveCommandGuardrail implements OutputGuardrail {

    private static final Pattern DESTRUCTIVE = Pattern.compile(
            "rm\\s+-rf|drop\\s+(table|database|schema)|truncate\\s+table|delete\\s+from|kubectl\\s+delete",
            Pattern.CASE_INSENSITIVE);

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM.text();
        if (text != null && DESTRUCTIVE.matcher(text).find()) {
            return fatal("Response contained a destructive command");
        }
        return success();
    }
}
