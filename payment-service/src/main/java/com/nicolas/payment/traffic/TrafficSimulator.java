package com.nicolas.payment.traffic;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.ConnectException;
import java.sql.SQLTransientConnectionException;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.nicolas.payment.scenario.ScenarioService;

@Component
public class TrafficSimulator {

    private static final Logger log = LoggerFactory.getLogger(TrafficSimulator.class);

    private static final int TIMEOUT_MS = 5000;

    private final ScenarioService scenarioService;

    public TrafficSimulator(ScenarioService scenarioService) {
        this.scenarioService = scenarioService;
    }

    @Scheduled(fixedRate = 500)
    public void processPayment() {
        String paymentId = UUID.randomUUID().toString().substring(0, 8);
        BigDecimal amount = BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(5, 2000)).setScale(2, RoundingMode.HALF_UP);

        switch (scenarioService.current()) {
            case NONE -> approved(paymentId, amount, latency(40, 120));
            case DB_POOL_EXHAUSTED -> dbPoolExhausted(paymentId);
            case FRAUD_API_DOWN -> fraudApiDown(paymentId, amount);
            case HIGH_LATENCY -> highLatency(paymentId, amount);
        }
    }

    private void approved(String paymentId, BigDecimal amount, int latencyMs) {
        log.info("Payment {} approved amount={} latencyMs={}", paymentId, amount, latencyMs);
    }

    private void dbPoolExhausted(String paymentId) {
        int waiting = ThreadLocalRandom.current().nextInt(20, 60);
        SQLTransientConnectionException cause = new SQLTransientConnectionException(
                "HikariPool-1 - Connection is not available, request timed out after 30000ms (total=10, active=10, idle=0, waiting=" + waiting + ")");
        log.error("Payment {} failed: could not persist transaction", paymentId, cause);
    }

    private void fraudApiDown(String paymentId, BigDecimal amount) {
        if (ThreadLocalRandom.current().nextInt(100) < 20) {
            approved(paymentId, amount, latency(60, 150));
            return;
        }
        ConnectException cause = new ConnectException("Connection refused: fraud-api.internal:8443");
        log.error("Payment {} failed: fraud check call to fraud-api failed", paymentId, cause);
    }

    private void highLatency(String paymentId, BigDecimal amount) {
        int latencyMs = latency(1500, 7000);
        if (latencyMs > TIMEOUT_MS) {
            log.error("Payment {} failed: upstream acquirer timed out after {}ms", paymentId, TIMEOUT_MS);
            return;
        }
        log.warn("Payment {} approved slowly amount={} latencyMs={} thresholdMs=1000", paymentId, amount, latencyMs);
    }

    private int latency(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max);
    }
}
