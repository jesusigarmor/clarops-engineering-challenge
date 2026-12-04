# A trace that reaches TTL_EXPIRED_FOR_EVENT. TTL is measured on the service clock, so the test
# waits for real (TTL 1s, delay 2s). The expected event arriving afterwards is rejected as late
# and the trace stays expired.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "expired-{{newUuid}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "nextExpectedEvent": "RULES_EVALUATED",
  "nextEventTtlSeconds": 1
}
HTTP 201
[Captures]
trace_id: jsonpath "$.traceId"

GET http://localhost:8080/api/traces/{{trace_id}}/status
[Options]
delay: 2000
HTTP 200
[Asserts]
jsonpath "$.status" == "TTL_EXPIRED_FOR_EVENT"
jsonpath "$.nextExpectedEvent" == "RULES_EVALUATED"

POST http://localhost:8080/api/events
{
  "eventId": "evt-b-{{newUuid}}",
  "traceId": "{{trace_id}}",
  "eventName": "RULES_EVALUATED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z"
}
HTTP 409
[Asserts]
jsonpath "$.outcome" == "REJECTED_LATE"

GET http://localhost:8080/api/traces/{{trace_id}}/status
HTTP 200
[Asserts]
jsonpath "$.status" == "TTL_EXPIRED_FOR_EVENT"
jsonpath "$.eventsReceived" == 1
