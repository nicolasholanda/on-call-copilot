package com.nicolas.payment.scenario;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class ScenarioController {

    private final ScenarioService scenarioService;
    private final String grafanaUrl;

    public ScenarioController(ScenarioService scenarioService, @Value("${grafana.url}") String grafanaUrl) {
        this.scenarioService = scenarioService;
        this.grafanaUrl = grafanaUrl;
    }

    @GetMapping("/")
    public String panel(Model model) {
        Scenario current = scenarioService.current();
        model.addAttribute("current", current);
        model.addAttribute("status", current.getStatus());
        model.addAttribute("scenarios", Arrays.stream(Scenario.values()).filter(s -> s != Scenario.NONE).toList());
        model.addAttribute("grafanaUrl", grafanaUrl);
        return "panel";
    }

    @PostMapping("/scenarios/{scenario}")
    public String activate(@PathVariable Scenario scenario) {
        scenarioService.activate(scenario);
        return "redirect:/";
    }

    @PostMapping("/scenarios/reset")
    public String reset() {
        scenarioService.reset();
        return "redirect:/";
    }
}
