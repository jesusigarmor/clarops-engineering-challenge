# Distributed Event Watchdog

A small Spring Boot service that receives distributed events, tracks each flow by `traceId`, and reports whether the
flow is started, waiting for another event, completed, or expired because an expected event did not arrive in time.

See [TASKS.md](TASKS.md) for how the work was split and [AI_USAGE.md](AI_USAGE.md) for how AI was used.

---

## Problem understanding

Services in a flow emit an event when they finish a step, and an event can say which event must come next and within
how many seconds. There are two hard parts. The first is detecting **silence**: a stuck service sends nothing, so the
watchdog must notice that an expected event never arrived. The second is **concurrency**: services emit events
independently, so events of the same trace can arrive at the same time and must not overwrite each other's update. The
watchdog observes and reports; it does not orchestrate the services.

Throughout the challenge, the thought process behind every step fed a personal knowledge bank of artifacts:
`problem_understanding`, `db_design`, `test_design`, `deliverable_requirements` and `unit_tests`. They were written
to be used as part of the prompts, so the AI worked from my own analysis instead of inferring it. Each prompt in [AI_USAGE.md](AI_USAGE.md) cites the artifacts it used.

|          Artifact          |                                                                                             Content                                                                                              |
|----------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `problem_understanding`    | My line-by-line analysis of the brief: what the service must do, the endpoint contracts, the status rules, the constraints to test, and Clara's open questions plus my own, each with an answer. |
| `db_design`                | The data model: tables, columns, constraints and indexes, from the first draft to the final design, with the reasoning behind each change.                                                       |
| `test_design`              | The TDD plan: the testing standard, the API under test, and every unit and Hurl test in given/when/then pseudocode, mapped to the requirement it validates.                                      |
| `deliverable_requirements` | The checklist of what the submission must include: schema and init script, README content, `TASKS.md`, `AI_USAGE.md`, tests, and what is out of scope.                                           |
| `unit_tests`               | Clara's testing requirements: the unit-test focus areas, the prompt standard, the minimum Hurl coverage and the suggested file structure.                                                        |

What we decided for the open questions:

| #  |                Question                 |                                                                               Decision                                                                                |
|----|-----------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1  | Same `eventId` received twice           | Not applied again. The stored outcome is replayed: `200 DUPLICATE` if it was applied, the same `409` if it was rejected. The same `eventId` on another trace → `409`. |
| 2  | Event different from the expected one   | `409 REJECTED_UNEXPECTED`; the event is stored and the trace keeps waiting.                                                                                           |
| 3  | Expected event after the TTL            | `409 REJECTED_LATE`; the trace becomes `TTL_EXPIRED_FOR_EVENT`.                                                                                                       |
| 4  | TTL from `occurredAt` or from reception | From reception: `deadline = received at + TTL` (inclusive). `occurredAt` comes from a clock we don't control.                                                         |
| 5  | Completed trace accepts more events     | No: `409 REJECTED_TRACE_CLOSED`. An expired trace rejects events the same way, except the late expected event (`REJECTED_LATE`).                                      |
| 6  | First event is also final               | The trace is created as `COMPLETED`.                                                                                                                                  |
| 7  | `ERROR` event that defines a next event | Normal transition: `result` describes the event, never the trace status.                                                                                              |
| 8  | How to store `metadata`                 | Accepted (must be a JSON object) but not stored; `traceId` / `eventId` are the correlation keys.                                                                      |
| 9  | Avoid inconsistent trace states         | One transaction per event, a row lock per trace, and DB `CHECK` constraints for state invariants.                                                                     |
| 10 | Unknown `traceId`                       | `404`.                                                                                                                                                                |

## Assumptions

- `eventId` is unique across all traces, and producers deliver at least once (retries happen).
- Event names are free-form strings, matched exactly (case- and whitespace-sensitive).
- The service clock is the time authority; producer clocks may be skewed.
- An applied event that is neither final nor expects a next event leaves the trace `STARTED` (open, nothing awaited).
- `COMPLETED` and `TTL_EXPIRED_FOR_EVENT` are terminal.
- `eventsReceived` counts applied events only; rejected events are kept in the history with their outcome.
- Out-of-order events (an older `occurredAt`) are not detected.

## Technical decisions

**Data model.** `trace` holds the current state (a snapshot of the last applied event, so `GET` reads one row), and
`trace_event` holds the full history, rejected events included, each with the `outcome` the watchdog decided. Internal
keys are UUIDs; the contract IDs are unique strings. The database enforces only keys, the contract's fixed values and
state invariants; single-field validation lives in the request DTO. No secondary indexes: every query uses a unique key.

```mermaid
erDiagram
    TRACE ||--o{ TRACE_EVENT : "has"
    TRACE {
        uuid id PK
        varchar trace_id UK
        varchar status
        varchar last_event_name
        varchar last_event_result
        varchar next_expected_event
        timestamptz next_expected_before
        int events_received
        timestamptz created_at
        timestamptz updated_at
    }
    TRACE_EVENT {
        uuid id PK
        varchar event_id UK
        uuid trace_ref FK
        varchar event_name
        varchar result
        timestamptz occurred_at
        timestamptz received_at
        varchar next_expected_event
        int next_event_ttl_seconds
        boolean final_event
        varchar outcome
    }
```

**Project order.** Database schema → DTO and repository layer → tests first (TDD) → services and controllers → review
loop → manual testing.

**TDD tests.** The tests were written before the implementation and started red.
- Unit tests (`TraceServiceTest`, 9 tests): the transition rules, with no Spring context and no mocks; the current
time is passed in, so expiry is tested without waiting.
- Hurl tests (9 flows): the public HTTP contract end to end, including the rules that depend on the database
(duplicates, a reused `eventId`).

**Structure.** `controller → service → repository`, with `model/{entity, dto, enums}` and a MapStruct mapper.
- `EventService` (`POST /events`, one transaction): locks the trace, checks for a duplicate, applies the rules and
stores the event with its outcome.
- `TraceService` (`GET /traces/{traceId}/status`): returns the status and holds the transition rules
(`start`, `apply`, `effectiveStatus`). Expiry is evaluated lazily when the status is read; there is no scheduler.

**Row lock.** `EventService` reads the trace with `SELECT … FOR UPDATE` before doing anything else, so events of the
same trace are processed one at a time and no update is lost. Two simultaneous *first* events for a new trace have no
row to lock; the second one hits the unique `trace_id` and gets `409`, and its retry succeeds.

**Error handling.** Services throw domain exceptions, and a single `@RestControllerAdvice` turns them into a plain-text
reason with the right status:

| Status |                                              When                                               |
|--------|-------------------------------------------------------------------------------------------------|
| 400    | Invalid event (field-level reasons) or malformed body                                           |
| 404    | Unknown trace                                                                                   |
| 409    | Event rejected (`REJECTED_*` in the reason), `eventId` used by another trace, conflicting write |
| 500    | Unexpected error (logged; no stack trace in the response)                                       |

## Trade-offs

- **Metadata is accepted but not read or stored.** Producers own that context; `traceId` and `eventId` are enough to
  find it.
- **No UI and no active alerting.** Expiry is detected when the status is read or when an event arrives; there is no
  scheduler or notification.
- **Plain-text errors** instead of a JSON error body: simpler, and the reason includes the rejected outcome.
- **Every integrity violation maps to `409` "retry"**, which in practice is the concurrent first-event case.
- **With more time:** a scheduler for proactive alerts, a trace history endpoint, storing metadata as JSONB, and an
  integration test for the row lock.

## How to run

Prerequisites: Java 21 (`sdk env` with SDKMAN), Docker and [Hurl](https://hurl.dev) (tested with 8.1.0).

```bash
cp docker/example.env docker/.env   # defaults match application.yaml
./mvnw spring-boot:run              # starts Postgres with Docker Compose, then the app on :8080
curl http://localhost:8080/api/health
```

If you already ran the base project, reset the database so the schema script runs:
`cd docker && docker-compose down -v`.

Unit tests: `./mvnw test -Dtest=TraceServiceTest`.

## How to run the Hurl tests

With the application running:

```bash
hurl --test hurl/*.hurl
```

Each run generates its own IDs, so the suite can be re-run against the same database. `ttl-expired-flow.hurl` takes
about 2 seconds because it waits for a real TTL to pass.

## Request and response examples

All endpoints are under `/api`.

**First event → `201 Created`**

```bash
curl -X POST http://localhost:8080/api/events -H 'Content-Type: application/json' -d '{
  "eventId": "evt-001", "traceId": "trace-123", "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS", "occurredAt": "2026-06-15T10:00:00Z",
  "nextExpectedEvent": "RULES_EVALUATED", "nextEventTtlSeconds": 120,
  "metadata": { "country": "MX" } }'
```

```json
{ "eventId": "evt-001", "traceId": "trace-123", "outcome": "APPLIED" }
```

**Status → `200 OK`**

```bash
curl http://localhost:8080/api/traces/trace-123/status
```

```json
{
  "traceId": "trace-123",
  "status": "WAITING_OTHER_EVENT",
  "lastEventName": "APPLICATION_RECEIVED",
  "lastEventResult": "SUCCESS",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextExpectedBefore": "2026-12-04T10:02:00Z",
  "eventsReceived": 1
}
```

**Same `eventId` again → `200 OK`**

```json
{ "eventId": "evt-001", "traceId": "trace-123", "outcome": "DUPLICATE" }
```

**Event that is not the expected one → `409 Conflict`**

```text
Event rejected (REJECTED_UNEXPECTED): the trace is waiting for a different event
```

**Invalid event → `400 Bad Request`**

```text
Invalid event: expectationComplete: nextExpectedEvent and nextEventTtlSeconds must be provided together
```

**Unknown trace → `404 Not Found`**

```text
Trace does-not-exist not found
```

