package com.nicolas.oncall.alert;

import java.util.List;
import java.util.Map;

public record GrafanaWebhook(String status, List<Alert> alerts) {

    public record Alert(String status, Map<String, String> labels, Map<String, String> annotations, String fingerprint) {
    }
}
