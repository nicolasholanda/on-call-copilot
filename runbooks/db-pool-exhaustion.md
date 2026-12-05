# Runbook: payment-service database connection pool exhaustion

## Symptoms
- Payments failing with `SQLTransientConnectionException`
- Log message: `HikariPool-1 - Connection is not available, request timed out after 30000ms`
- Pool stats show `active` equal to `total` and a growing `waiting` count

## Root cause
Traffic exceeds the capacity of the HikariCP connection pool (default 10 connections). Requests wait for a free connection until they time out.

## Diagnosis
1. Query Loki: `{app="payment-service", level="ERROR"} |= "HikariPool"`
2. Confirm `active=10` and `idle=0` in the error messages
3. Check that the database itself is healthy (no connection refused errors)

## Remediation
Apply action `INCREASE_DB_POOL` to raise the pool size.

## Verification
- payment-service status returns to `OK`
- No new `HikariPool` errors in Loki for 1 minute
