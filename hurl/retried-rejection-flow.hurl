# A redelivered rejected event gets the same rejection again, never a DUPLICATE that looks like success.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "retried-{{newUuid}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "finalEvent": true
}
HTTP 201
[Captures]
trace_id: jsonpath "$.traceId"

POST http://localhost:8080/api/events
{
  "eventId": "{{trace_id}}-late-event",
  "traceId": "{{trace_id}}",
  "eventName": "RULES_EVALUATED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:01:00Z"
}
HTTP 409
[Asserts]
body contains "REJECTED_TRACE_CLOSED"

POST http://localhost:8080/api/events
{
  "eventId": "{{trace_id}}-late-event",
  "traceId": "{{trace_id}}",
  "eventName": "RULES_EVALUATED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:01:00Z"
}
HTTP 409
[Asserts]
body contains "REJECTED_TRACE_CLOSED"

GET http://localhost:8080/api/traces/{{trace_id}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "COMPLETED"
jsonpath "$.eventsReceived" == 1
