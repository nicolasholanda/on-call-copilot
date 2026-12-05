package com.nicolas.oncall.ai;

import java.util.List;

import dev.langchain4j.model.output.structured.Description;

public record IncidentAnalysis(
        @Description("CRITICAL, HIGH, MEDIUM or LOW") String severity,
        @Description("One sentence summary of what is happening") String summary,
        @Description("Most likely root cause based on the logs") String rootCause,
        @Description("Concrete evidence found in the logs, such as error messages and counts") List<String> evidence,
        @Description("File name of the runbook that covers this problem, or null if none matched") String runbook,
        @Description("INCREASE_DB_POOL, ENABLE_FRAUD_FALLBACK, SCALE_OUT, ESCALATE or NONE") String suggestedAction) {
}
