package com.clara.challenge.exception;

import com.clara.challenge.model.enums.EventOutcome;

public class EventRejectedException extends RuntimeException {

  public EventRejectedException(EventOutcome outcome) {
    super("Event rejected (" + outcome + "): " + reason(outcome));
  }

  private static String reason(EventOutcome outcome) {
    return switch (outcome) {
      case REJECTED_UNEXPECTED -> "the trace is waiting for a different event";
      case REJECTED_LATE -> "the expected event arrived after its deadline";
      case REJECTED_TRACE_CLOSED -> "the trace no longer accepts events";
      case APPLIED, DUPLICATE ->
          throw new IllegalArgumentException(outcome + " is not a rejection");
    };
  }
}
