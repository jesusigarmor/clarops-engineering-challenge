package com.clara.challenge.service;

import com.clara.challenge.exception.ConcurrentWriteException;
import com.clara.challenge.exception.EventIdConflictException;
import com.clara.challenge.exception.PersistenceFailureException;
import com.clara.challenge.mapper.TraceMapper;
import com.clara.challenge.model.dto.EventRequest;
import com.clara.challenge.model.dto.EventResponse;
import com.clara.challenge.model.entity.TraceEntity;
import com.clara.challenge.model.entity.TraceEventEntity;
import com.clara.challenge.model.enums.EventOutcome;
import com.clara.challenge.repository.TraceEventRepository;
import com.clara.challenge.repository.TraceRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EventService {

  private final TraceRepository traceRepository;
  private final TraceEventRepository traceEventRepository;
  private final TraceService traceService;
  private final TraceMapper traceMapper;

  @Transactional
  public EventResponse ingest(EventRequest request) {
    try {
      String ownerTraceId = traceEventRepository.findTraceIdByEventId(request.getEventId());
      if (ownerTraceId != null) {
        if (!ownerTraceId.equals(request.getTraceId())) {
          throw new EventIdConflictException(request.getEventId(), ownerTraceId);
        }
        return response(request, EventOutcome.DUPLICATE);
      }

      Instant now = Instant.now();
      TraceEventEntity event = traceMapper.toEventEntity(request);
      event.setReceivedAt(now);

      TraceEntity trace = traceRepository.findByTraceId(request.getTraceId());
      EventOutcome outcome;
      if (trace == null) {
        trace = traceService.start(request.getTraceId(), event, now);
        trace.setCreatedAt(now);
        outcome = EventOutcome.APPLIED;
      } else {
        outcome = traceService.apply(trace, event, now);
      }
      trace.setUpdatedAt(now);
      trace = traceRepository.save(trace);

      event.setTrace(trace);
      event.setOutcome(outcome);
      // Flush here so constraint violations surface inside this try, not at commit.
      traceEventRepository.saveAndFlush(event);
      return response(request, outcome);
    } catch (DataIntegrityViolationException ex) {
      throw new ConcurrentWriteException(request.getEventId(), ex);
    } catch (DataAccessException ex) {
      throw new PersistenceFailureException("Could not store event " + request.getEventId(), ex);
    }
  }

  private static EventResponse response(EventRequest request, EventOutcome outcome) {
    return EventResponse.builder()
        .eventId(request.getEventId())
        .traceId(request.getTraceId())
        .outcome(outcome)
        .build();
  }
}
