package com.nicolas.oncall.incident;

import com.nicolas.oncall.payment.RemediationAction;

public class Incident {

    private final String id;
    private final String title;
    private final String description;
    private final String fingerprint;
    private volatile String threadTs;
    private volatile IncidentStatus status = IncidentStatus.OPEN;
    private volatile RemediationAction pendingAction;
    private volatile String pendingActionTs;
    private volatile RunbookDraft pendingRunbook;
    private volatile String pendingRunbookTs;

    public Incident(String id, String title, String description, String fingerprint) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.fingerprint = fingerprint;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getFingerprint() {
        return fingerprint;
    }

    public String getThreadTs() {
        return threadTs;
    }

    public void setThreadTs(String threadTs) {
        this.threadTs = threadTs;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public void proposeAction(RemediationAction action, String messageTs) {
        this.pendingAction = action;
        this.pendingActionTs = messageTs;
    }

    public synchronized RemediationAction takePendingAction() {
        RemediationAction action = pendingAction;
        pendingAction = null;
        return action;
    }

    public String getPendingActionTs() {
        return pendingActionTs;
    }

    public void proposeRunbook(RunbookDraft draft, String messageTs) {
        this.pendingRunbook = draft;
        this.pendingRunbookTs = messageTs;
    }

    public synchronized RunbookDraft takePendingRunbook() {
        RunbookDraft draft = pendingRunbook;
        pendingRunbook = null;
        return draft;
    }

    public String getPendingRunbookTs() {
        return pendingRunbookTs;
    }
}
