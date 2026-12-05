package com.nicolas.oncall.alert;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.nicolas.oncall.incident.IncidentService;

@RestController
public class AlertController {

    private static final Logger log = LoggerFactory.getLogger(AlertController.class);

    private final IncidentService incidentService;

    public AlertController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PostMapping("/alerts")
    public ResponseEntity<Void> receive(@RequestBody GrafanaWebhook webhook) {
        for (GrafanaWebhook.Alert alert : webhook.alerts()) {
            log.info("Received {} alert {}", alert.status(), alert.labels().get("alertname"));
            if ("firing".equals(alert.status())) {
                incidentService.open(alert.labels().getOrDefault("alertname", "Alert"),
                        alert.annotations().getOrDefault("description", ""), alert.fingerprint());
            } else if ("resolved".equals(alert.status())) {
                incidentService.resolveAlert(alert.fingerprint());
            }
        }
        return ResponseEntity.accepted().build();
    }
}
