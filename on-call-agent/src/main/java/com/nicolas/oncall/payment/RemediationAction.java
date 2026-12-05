package com.nicolas.oncall.payment;

import java.util.Arrays;
import java.util.Optional;

public enum RemediationAction {
    INCREASE_DB_POOL,
    ENABLE_FRAUD_FALLBACK,
    SCALE_OUT;

    public static Optional<RemediationAction> parse(String value) {
        return Arrays.stream(values()).filter(a -> a.name().equalsIgnoreCase(value == null ? "" : value.trim())).findFirst();
    }
}
