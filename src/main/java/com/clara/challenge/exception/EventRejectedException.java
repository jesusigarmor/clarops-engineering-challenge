package com.clara.challenge.exception;

import com.clara.challenge.model.dto.EventResponse;
import lombok.Getter;

@Getter
public class EventRejectedException extends RuntimeException {

  private final EventResponse response;

  public EventRejectedException(EventResponse response) {
    super(message(response));
    this.response = response;
  }

  private static String message(EventResponse response) {
    return "Event rejected (" + response.getOutcome() + "): " + reason(response);
  }

  private static String reason(EventResponse response) {
    return switch (response.getOutcome()) {
      case REJECTED_UNEXPECTED -> "the trace is waiting for a different event";
      case REJECTED_LATE -> "the expected event arrived after its deadline";
      case REJECTED_TRACE_CLOSED -> "the trace no longer accepts events";
      default -> "the event was not applied to the trace";
    };
  }
}
