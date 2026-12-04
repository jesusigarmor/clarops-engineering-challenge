package com.clara.challenge.service;

import com.clara.challenge.exception.EventIdConflictException;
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
    // Lock first: events of one trace are processed one at a time, and the duplicate check
    // below sees anything a concurrent request on the same trace has just committed.
    TraceEntity trace = traceRepository.findByTraceIdForUpdate(request.getTraceId());

    TraceEventEntity previous = traceEventRepository.findByEventId(request.getEventId());
    if (previous != null) {
      String ownerTraceId = previous.getTrace().getTraceId();
      if (!ownerTraceId.equals(request.getTraceId())) {
        throw new EventIdConflictException(request.getEventId(), ownerTraceId);
      }
      // A redelivery gets the same answer as the original: DUPLICATE if it was applied,
      // the same rejection otherwise.
      EventOutcome previousOutcome = previous.getOutcome();
      return response(
          request,
          previousOutcome == EventOutcome.APPLIED ? EventOutcome.DUPLICATE : previousOutcome);
    }

    Instant now = Instant.now();
    TraceEventEntity event = traceMapper.toEventEntity(request);
    event.setReceivedAt(now);

    EventOutcome outcome;
    if (trace == null) {
      trace = traceRepository.save(traceService.start(request.getTraceId(), event, now));
      outcome = EventOutcome.APPLIED;
    } else {
      outcome = traceService.apply(trace, event, now);
    }

    event.setTrace(trace);
    event.setOutcome(outcome);
    traceEventRepository.save(event);
    return response(request, outcome);
  }

  private static EventResponse response(EventRequest request, EventOutcome outcome) {
    return EventResponse.builder()
        .eventId(request.getEventId())
        .traceId(request.getTraceId())
        .outcome(outcome)
        .build();
  }
}
