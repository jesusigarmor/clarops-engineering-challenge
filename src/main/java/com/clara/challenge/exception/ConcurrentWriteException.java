package com.clara.challenge.exception;

import lombok.Getter;

@Getter
public class ConcurrentWriteException extends RuntimeException {

  private final String eventId;

  public ConcurrentWriteException(String eventId, Throwable cause) {
    super("Conflicting concurrent write for event " + eventId + ", retry the event", cause);
    this.eventId = eventId;
  }
}
