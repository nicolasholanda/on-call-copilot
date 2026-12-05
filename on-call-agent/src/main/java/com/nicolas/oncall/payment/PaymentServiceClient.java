package com.nicolas.oncall.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentServiceClient {

    private final RestClient restClient;

    public PaymentServiceClient(@Value("${payment-service.url}") String url) {
        this.restClient = RestClient.create(url);
    }

    public ActionResult apply(RemediationAction action) {
        return restClient.post().uri("/admin/actions/{action}", action.name()).retrieve().body(ActionResult.class);
    }

    public String status() {
        return restClient.get().uri("/admin/status").retrieve().body(String.class);
    }

    public record ActionResult(String action, boolean resolved, String status) {
    }
}
