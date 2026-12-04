package com.nicolas.payment.scenario;

public enum Scenario {
    NONE("Healthy", "Normal traffic, all payments approved", ServiceStatus.OK),
    DB_POOL_EXHAUSTED("Exhaust DB connection pool", "HikariPool runs out of connections, payments time out", ServiceStatus.DOWN),
    FRAUD_API_DOWN("Take fraud-api down", "Downstream fraud-api refuses connections", ServiceStatus.DEGRADED),
    HIGH_LATENCY("Latency spike", "Slow responses, some requests exceed the timeout", ServiceStatus.DEGRADED);

    private final String label;
    private final String description;
    private final ServiceStatus status;

    Scenario(String label, String description, ServiceStatus status) {
        this.label = label;
        this.description = description;
        this.status = status;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public ServiceStatus getStatus() {
        return status;
    }
}
