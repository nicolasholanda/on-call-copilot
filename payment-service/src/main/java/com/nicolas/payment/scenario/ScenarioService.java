package com.nicolas.payment.scenario;

import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ScenarioService {

    private static final Logger log = LoggerFactory.getLogger(ScenarioService.class);

    private final AtomicReference<Scenario> current = new AtomicReference<>(Scenario.NONE);

    public Scenario current() {
        return current.get();
    }

    public void activate(Scenario scenario) {
        Scenario previous = current.getAndSet(scenario);
        if (previous != scenario) {
            log.info("Scenario changed from {} to {}", previous, scenario);
        }
    }

    public void reset() {
        activate(Scenario.NONE);
    }

    public boolean apply(RemediationAction action) {
        Scenario active = current.get();
        if (action.getFixes() != active) {
            log.warn("Remediation {} applied but had no effect on scenario {}", action, active);
            return false;
        }
        log.info("Remediation {} applied, scenario {} resolved", action, active);
        reset();
        return true;
    }
}
