# An unknown traceId returns 404.
GET http://localhost:8080/api/traces/unknown-{{newUuid}}/status
HTTP 404

# Payload validation: nextExpectedEvent without nextEventTtlSeconds returns 400.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "invalid-{{newUuid}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "nextExpectedEvent": "RULES_EVALUATED"
}
HTTP 400
