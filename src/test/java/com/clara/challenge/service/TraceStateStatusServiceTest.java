package com.clara.challenge.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.clara.challenge.model.entity.TraceEntity;
import com.clara.challenge.model.entity.TraceEventEntity;
import com.clara.challenge.model.enums.EventOutcome;
import com.clara.challenge.model.enums.TraceStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TraceStateStatusServiceTest {

  private static final String SAMPLE_TRACE_ID = "trace-1";
  private static final String SAMPLE_FIRST_EVENT = "APPLICATION_RECEIVED";
  private static final String SAMPLE_NEXT_EVENT = "RULES_EVALUATED";
  private static final String SAMPLE_UNEXPECTED_EVENT = "CARD_ISSUED";

  /** Deliberately far from NOW: the producer's clock must never drive timing. */
  private static final Instant SAMPLE_OCCURRED_AT = Instant.parse("2020-01-01T00:00:00Z");

  private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
  private static final Instant DEADLINE = NOW.plusSeconds(60);

  private final TraceStateStatusService traceStateStatusService = new TraceStateStatusService();

  @Test
  void shouldStartTraceAsStarted_WhenFirstEventHasNoNextEventAndIsNotFinal() {
    // Arrange
    TraceEventEntity firstEvent = TraceEventEntity.builder().eventName(SAMPLE_FIRST_EVENT).build();

    // Act
    TraceEntity trace = traceStateStatusService.start(SAMPLE_TRACE_ID, firstEvent, NOW);

    // Assert
    assertThat(trace.getTraceId()).isEqualTo(SAMPLE_TRACE_ID);
    assertThat(trace.getStatus()).isEqualTo(TraceStatus.STARTED);
    assertThat(trace.getLastEventName()).isEqualTo(SAMPLE_FIRST_EVENT);
    assertThat(trace.getEventsReceived()).isEqualTo(1);
  }

  @Test
  void shouldStartTraceAsWaiting_WhenFirstEventDefinesNextExpectedEvent() {
    // Arrange
    TraceEventEntity firstEvent =
        TraceEventEntity.builder()
            .eventName(SAMPLE_FIRST_EVENT)
            .nextExpectedEvent(SAMPLE_NEXT_EVENT)
            .nextEventTtlSeconds(60)
            .build();

    // Act
    TraceEntity trace = traceStateStatusService.start(SAMPLE_TRACE_ID, firstEvent, NOW);

    // Assert
    assertThat(trace.getStatus()).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
    assertThat(trace.getNextExpectedEvent()).isEqualTo(SAMPLE_NEXT_EVENT);
  }

  @Test
  void shouldStartTraceAsCompleted_WhenFirstEventIsFinal() {
    // Arrange
    TraceEventEntity firstEvent =
        TraceEventEntity.builder().eventName(SAMPLE_FIRST_EVENT).finalEvent(true).build();

    // Act
    TraceEntity trace = traceStateStatusService.start(SAMPLE_TRACE_ID, firstEvent, NOW);

    // Assert
    assertThat(trace.getStatus()).isEqualTo(TraceStatus.COMPLETED);
  }

  @Test
  void shouldSetDeadlineFromReceivedTime_WhenEventDefinesNextExpectedEvent() {
    // Arrange
    TraceEventEntity firstEvent =
        TraceEventEntity.builder()
            .eventName(SAMPLE_FIRST_EVENT)
            .occurredAt(SAMPLE_OCCURRED_AT)
            .nextExpectedEvent(SAMPLE_NEXT_EVENT)
            .nextEventTtlSeconds(120)
            .build();

    // Act
    TraceEntity trace = traceStateStatusService.start(SAMPLE_TRACE_ID, firstEvent, NOW);

    // Assert
    assertThat(trace.getNextExpectedBefore()).isEqualTo(NOW.plusSeconds(120));
  }

  @Test
  void shouldApplyExpectedEvent_WhenItArrivesExactlyAtDeadline() {
    // Arrange
    TraceEntity trace =
        TraceEntity.builder()
            .traceId(SAMPLE_TRACE_ID)
            .status(TraceStatus.WAITING_OTHER_EVENT)
            .nextExpectedEvent(SAMPLE_NEXT_EVENT)
            .nextExpectedBefore(DEADLINE)
            .eventsReceived(1)
            .build();
    TraceEventEntity expectedEvent =
        TraceEventEntity.builder().eventName(SAMPLE_NEXT_EVENT).finalEvent(true).build();

    // Act
    EventOutcome outcome = traceStateStatusService.apply(trace, expectedEvent, DEADLINE);

    // Assert
    assertThat(outcome).isEqualTo(EventOutcome.APPLIED);
    assertThat(trace.getStatus()).isEqualTo(TraceStatus.COMPLETED);
    assertThat(trace.getLastEventName()).isEqualTo(SAMPLE_NEXT_EVENT);
    assertThat(trace.getEventsReceived()).isEqualTo(2);
  }

  @Test
  void shouldReportTtlExpired_WhenDeadlinePassedWithoutExpectedEvent() {
    // Arrange
    TraceEntity trace =
        TraceEntity.builder()
            .traceId(SAMPLE_TRACE_ID)
            .status(TraceStatus.WAITING_OTHER_EVENT)
            .nextExpectedEvent(SAMPLE_NEXT_EVENT)
            .nextExpectedBefore(DEADLINE)
            .build();

    // Act
    TraceStatus status = traceStateStatusService.effectiveStatus(trace, DEADLINE.plusSeconds(1));

    // Assert
    assertThat(status).isEqualTo(TraceStatus.TTL_EXPIRED_FOR_EVENT);
  }

  @Test
  void shouldRejectAsLateAndExpireTrace_WhenExpectedEventArrivesAfterDeadline() {
    // Arrange
    TraceEntity trace =
        TraceEntity.builder()
            .traceId(SAMPLE_TRACE_ID)
            .status(TraceStatus.WAITING_OTHER_EVENT)
            .nextExpectedEvent(SAMPLE_NEXT_EVENT)
            .nextExpectedBefore(DEADLINE)
            .eventsReceived(1)
            .build();
    TraceEventEntity lateEvent = TraceEventEntity.builder().eventName(SAMPLE_NEXT_EVENT).build();

    // Act
    EventOutcome outcome = traceStateStatusService.apply(trace, lateEvent, DEADLINE.plusSeconds(1));

    // Assert
    assertThat(outcome).isEqualTo(EventOutcome.REJECTED_LATE);
    assertThat(trace.getStatus()).isEqualTo(TraceStatus.TTL_EXPIRED_FOR_EVENT);
    assertThat(trace.getEventsReceived()).isEqualTo(1);
  }

  @Test
  void shouldRejectAsUnexpected_WhenEventNameDiffersFromExpected() {
    // Arrange
    TraceEntity trace =
        TraceEntity.builder()
            .traceId(SAMPLE_TRACE_ID)
            .status(TraceStatus.WAITING_OTHER_EVENT)
            .nextExpectedEvent(SAMPLE_NEXT_EVENT)
            .nextExpectedBefore(DEADLINE)
            .build();
    TraceEventEntity unexpectedEvent =
        TraceEventEntity.builder().eventName(SAMPLE_UNEXPECTED_EVENT).build();

    // Act
    EventOutcome outcome =
        traceStateStatusService.apply(trace, unexpectedEvent, NOW.plusSeconds(10));

    // Assert
    assertThat(outcome).isEqualTo(EventOutcome.REJECTED_UNEXPECTED);
    assertThat(trace.getStatus()).isEqualTo(TraceStatus.WAITING_OTHER_EVENT);
    assertThat(trace.getNextExpectedEvent()).isEqualTo(SAMPLE_NEXT_EVENT);
    assertThat(trace.getNextExpectedBefore()).isEqualTo(DEADLINE);
  }

  @Test
  void shouldRejectAsTraceClosed_WhenTraceIsCompleted() {
    // Arrange
    TraceEntity trace =
        TraceEntity.builder().traceId(SAMPLE_TRACE_ID).status(TraceStatus.COMPLETED).build();
    TraceEventEntity anyEvent =
        TraceEventEntity.builder().eventName(SAMPLE_UNEXPECTED_EVENT).build();

    // Act
    EventOutcome outcome = traceStateStatusService.apply(trace, anyEvent, NOW.plusSeconds(10));

    // Assert
    assertThat(outcome).isEqualTo(EventOutcome.REJECTED_TRACE_CLOSED);
    assertThat(trace.getStatus()).isEqualTo(TraceStatus.COMPLETED);
  }
}
