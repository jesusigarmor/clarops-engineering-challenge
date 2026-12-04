package com.clara.challenge.service;

import com.clara.challenge.exception.PersistenceFailureException;
import com.clara.challenge.exception.TraceNotFoundException;
import com.clara.challenge.mapper.TraceMapper;
import com.clara.challenge.model.dto.TraceStatusResponse;
import com.clara.challenge.model.entity.TraceEntity;
import com.clara.challenge.model.entity.TraceEventEntity;
import com.clara.challenge.model.enums.EventOutcome;
import com.clara.challenge.model.enums.TraceStatus;
import com.clara.challenge.repository.TraceRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TraceService {

  private final TraceRepository traceRepository;
  private final TraceMapper traceMapper;

  public TraceStatusResponse getStatus(String traceId) {
    TraceEntity trace;
    try {
      trace = traceRepository.findByTraceId(traceId);
    } catch (DataAccessException ex) {
      throw new PersistenceFailureException("Could not read trace " + traceId, ex);
    }
    if (trace == null) {
      throw new TraceNotFoundException(traceId);
    }
    return traceMapper.toStatusResponse(trace, effectiveStatus(trace, Instant.now()));
  }

  public TraceEntity start(String traceId, TraceEventEntity event, Instant now) {
    TraceEntity trace = TraceEntity.builder().traceId(traceId).build();
    applyEvent(trace, event, now);
    return trace;
  }

  public EventOutcome apply(TraceEntity trace, TraceEventEntity event, Instant now) {
    return switch (effectiveStatus(trace, now)) {
      case COMPLETED -> EventOutcome.REJECTED_TRACE_CLOSED;
      case TTL_EXPIRED_FOR_EVENT -> {
        trace.setStatus(TraceStatus.TTL_EXPIRED_FOR_EVENT);
        yield isExpected(trace, event)
            ? EventOutcome.REJECTED_LATE
            : EventOutcome.REJECTED_TRACE_CLOSED;
      }
      case WAITING_OTHER_EVENT -> {
        if (!isExpected(trace, event)) {
          yield EventOutcome.REJECTED_UNEXPECTED;
        }
        applyEvent(trace, event, now);
        yield EventOutcome.APPLIED;
      }
      case STARTED -> {
        applyEvent(trace, event, now);
        yield EventOutcome.APPLIED;
      }
    };
  }

  public TraceStatus effectiveStatus(TraceEntity trace, Instant now) {
    boolean deadlinePassed =
        trace.getStatus() == TraceStatus.WAITING_OTHER_EVENT
            && now.isAfter(trace.getNextExpectedBefore());
    return deadlinePassed ? TraceStatus.TTL_EXPIRED_FOR_EVENT : trace.getStatus();
  }

  private static boolean isExpected(TraceEntity trace, TraceEventEntity event) {
    return event.getEventName().equals(trace.getNextExpectedEvent());
  }

  private static void applyEvent(TraceEntity trace, TraceEventEntity event, Instant now) {
    trace.setLastEventName(event.getEventName());
    trace.setLastEventResult(event.getResult());
    trace.setEventsReceived(trace.getEventsReceived() + 1);

    if (event.isFinalEvent()) {
      trace.setStatus(TraceStatus.COMPLETED);
      clearExpectation(trace);
    } else if (event.getNextExpectedEvent() != null) {
      trace.setStatus(TraceStatus.WAITING_OTHER_EVENT);
      trace.setNextExpectedEvent(event.getNextExpectedEvent());
      trace.setNextExpectedBefore(now.plusSeconds(event.getNextEventTtlSeconds()));
    } else {
      trace.setStatus(TraceStatus.STARTED);
      clearExpectation(trace);
    }
  }

  private static void clearExpectation(TraceEntity trace) {
    trace.setNextExpectedEvent(null);
    trace.setNextExpectedBefore(null);
  }
}
