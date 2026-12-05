package com.nicolas.payment.scenario;

public enum RemediationAction {
    INCREASE_DB_POOL(Scenario.DB_POOL_EXHAUSTED),
    ENABLE_FRAUD_FALLBACK(Scenario.FRAUD_API_DOWN),
    SCALE_OUT(Scenario.HIGH_LATENCY);

    private final Scenario fixes;

    RemediationAction(Scenario fixes) {
        this.fixes = fixes;
    }

    public Scenario getFixes() {
        return fixes;
    }
}
