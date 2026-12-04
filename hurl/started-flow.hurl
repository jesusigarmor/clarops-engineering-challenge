# A trace that starts and stays in STARTED.
POST http://localhost:8080/api/events
{
  "eventId": "evt-a-{{newUuid}}",
  "traceId": "started-{{newUuid}}",
  "eventName": "APPLICATION_RECEIVED",
  "result": "SUCCESS",
  "occurredAt": "2026-06-15T10:00:00Z",
  "metadata": { "country": "MX", "entityId": "company-123" }
}
HTTP 201
[Captures]
trace_id: jsonpath "$.traceId"
[Asserts]
jsonpath "$.outcome" == "APPLIED"

GET http://localhost:8080/api/traces/{{trace_id}}/status
HTTP 200
[Asserts]
jsonpath "$.traceId" == "{{trace_id}}"
jsonpath "$.status" == "STARTED"
jsonpath "$.lastEventName" == "APPLICATION_RECEIVED"
jsonpath "$.eventsReceived" == 1
jsonpath "$.nextExpectedEvent" == null
