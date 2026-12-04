# A redelivered eventId is acknowledged with 200 DUPLICATE and not applied again.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "duplicate-{{newUuid}}",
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
  "traceId": "{{trace_id}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z"
}
HTTP 200
[Asserts]
jsonpath "$.outcome" == "DUPLICATE"
jsonpath "$.eventId" == "{{event_id}}"

GET http://localhost:8080/api/traces/{{trace_id}}/status
HTTP 200
[Asserts]
jsonpath "$.eventsReceived" == 1
