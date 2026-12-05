package com.nicolas.oncall.incident;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

@Component
public class IncidentRegistry {

    private final Map<String, Incident> incidents = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger();

    public synchronized Optional<Incident> createIfAbsent(String title, String description, String fingerprint) {
        boolean alreadyOpen = incidents.values().stream()
                .anyMatch(i -> i.getStatus() == IncidentStatus.OPEN && i.getFingerprint().equals(fingerprint));
        if (alreadyOpen) {
            return Optional.empty();
        }
        String id = "INC-" + sequence.incrementAndGet();
        Incident incident = new Incident(id, title, description, fingerprint);
        incidents.put(id, incident);
        return Optional.of(incident);
    }

    public Optional<Incident> find(String id) {
        return Optional.ofNullable(incidents.get(id));
    }

    public Optional<Incident> findByThreadTs(String threadTs) {
        return incidents.values().stream().filter(i -> threadTs.equals(i.getThreadTs())).findFirst();
    }

    public Optional<Incident> findOpenByFingerprint(String fingerprint) {
        return incidents.values().stream()
                .filter(i -> i.getStatus() == IncidentStatus.OPEN && i.getFingerprint().equals(fingerprint))
                .findFirst();
    }
}
