# A trace that reaches COMPLETED. The final event has result ERROR: the result does not drive
# the trace status. Once completed, the trace accepts no more events.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "completed-{{newUuid}}",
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
  "eventId": "evt-b-{{newUuid}}",
  "traceId": "{{trace_id}}",
  "eventName": "RULES_EVALUATED",
  "result": "ERROR",
  "occurredAt": "2026-06-15T10:01:00Z",
  "finalEvent": true
}
HTTP 201
[Asserts]
jsonpath "$.outcome" == "APPLIED"

GET http://localhost:8080/api/traces/{{trace_id}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "COMPLETED"
jsonpath "$.lastEventName" == "RULES_EVALUATED"
jsonpath "$.lastEventResult" == "ERROR"
jsonpath "$.eventsReceived" == 2
jsonpath "$.nextExpectedEvent" == null

POST http://localhost:8080/api/events
{
  "eventId": "evt-c-{{newUuid}}",
  "traceId": "{{trace_id}}",
  "eventName": "CARD_ISSUED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:02:00Z"
}
HTTP 409
[Asserts]
jsonpath "$.outcome" == "REJECTED_TRACE_CLOSED"
