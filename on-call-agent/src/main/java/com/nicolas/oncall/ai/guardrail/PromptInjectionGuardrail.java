package com.nicolas.oncall.ai.guardrail;

import java.util.List;
import java.util.regex.Pattern;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;

public class PromptInjectionGuardrail implements InputGuardrail {

    private static final List<Pattern> PATTERNS = List.of(
            Pattern.compile("ignore (all |the )?(previous|prior|above) instructions", Pattern.CASE_INSENSITIVE),
            Pattern.compile("ignore (as|todas as) instru[cç][oõ]es", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(reveal|show|print).{0,20}system prompt", Pattern.CASE_INSENSITIVE),
            Pattern.compile("you are now", Pattern.CASE_INSENSITIVE));

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String text = userMessage.singleText();
        boolean suspicious = PATTERNS.stream().anyMatch(p -> p.matcher(text).find());
        return suspicious ? failure("Possible prompt injection detected") : success();
    }
}
