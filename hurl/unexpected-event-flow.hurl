# An event other than the expected one is rejected (409) and the trace keeps waiting.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "unexpected-{{newUuid}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextEventTtlSeconds": 300
}
HTTP 201
[Captures]
trace_id: jsonpath "$.traceId"

POST http://localhost:8080/api/events
{
  "eventId": "evt-c-{{newUuid}}",
  "traceId": "{{trace_id}}",
  "eventName": "CARD_ISSUED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:30Z"
}
HTTP 409
[Asserts]
jsonpath "$.outcome" == "REJECTED_UNEXPECTED"

GET http://localhost:8080/api/traces/{{trace_id}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "WAITING_OTHER_EVENT"
jsonpath "$.nextExpectedEvent" == "RULES_EVALUATED"
jsonpath "$.eventsReceived" == 1
