package com.clara.challenge.exception;

import lombok.Getter;

@Getter
public class EventIdConflictException extends RuntimeException {

  private final String eventId;
  private final String ownerTraceId;

  public EventIdConflictException(String eventId, String ownerTraceId) {
    super("eventId " + eventId + " was already received for trace " + ownerTraceId);
    this.eventId = eventId;
    this.ownerTraceId = ownerTraceId;
  }
}
