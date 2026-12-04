# An eventId already received for one trace is rejected (409) when sent for another trace,
# and nothing is created for that other trace.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "reused-{{newUuid}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z"
}
HTTP 201
[Captures]
event_id: jsonpath "$.eventId"
trace_id: jsonpath "$.traceId"

POST http://localhost:8080/api/events
{
  "eventId": "{{event_id}}",
  "traceId": "{{trace_id}}-other",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z"
}
HTTP 409
[Asserts]
body contains "already received for trace {{trace_id}}"

GET http://localhost:8080/api/traces/{{trace_id}}-other/status
HTTP 404
