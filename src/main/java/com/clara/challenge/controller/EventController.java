package com.clara.challenge.controller;

import com.clara.challenge.exception.EventRejectedException;
import com.clara.challenge.model.dto.EventRequest;
import com.clara.challenge.model.dto.EventResponse;
import com.clara.challenge.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class EventController {

  private final EventService eventService;

  @PostMapping("/events")
  public ResponseEntity<EventResponse> receive(@Valid @RequestBody EventRequest request) {
    EventResponse response = eventService.ingest(request);
    return switch (response.getOutcome()) {
      case APPLIED -> ResponseEntity.status(HttpStatus.CREATED).body(response);
      case DUPLICATE -> ResponseEntity.ok(response);
      case REJECTED_UNEXPECTED, REJECTED_LATE, REJECTED_TRACE_CLOSED ->
          throw new EventRejectedException(response.getOutcome());
    };
  }
}
