package com.nicolas.payment.scenario;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final ScenarioService scenarioService;

    public AdminController(ScenarioService scenarioService) {
        this.scenarioService = scenarioService;
    }

    @GetMapping("/status")
    public StatusResponse status() {
        Scenario current = scenarioService.current();
        return new StatusResponse(current.getStatus(), current);
    }

    @PostMapping("/actions/{action}")
    public ActionResponse apply(@PathVariable RemediationAction action) {
        boolean resolved = scenarioService.apply(action);
        return new ActionResponse(action, resolved, scenarioService.current().getStatus());
    }

    public record StatusResponse(ServiceStatus status, Scenario scenario) {
    }

    public record ActionResponse(RemediationAction action, boolean resolved, ServiceStatus status) {
    }
}
