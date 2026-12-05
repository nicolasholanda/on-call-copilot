# Runbook: payment-service high latency

## Symptoms
- WARN logs `approved slowly` with `latencyMs` well above `thresholdMs=1000`
- ERROR logs `upstream acquirer timed out after 5000ms`

## Root cause
The service is saturated and cannot process payments fast enough, so calls to the acquirer pile up and exceed the timeout.

## Diagnosis
1. Query Loki: `{app="payment-service"} |~ "approved slowly|timed out"`
2. Confirm latency grew across all payments, not a single acquirer
3. Make sure there are no database pool or connection refused errors, which point to a different problem

## Remediation
Apply action `SCALE_OUT` to add instances of payment-service.

## Verification
- payment-service status returns to `OK`
- `latencyMs` back under 200ms in Loki
