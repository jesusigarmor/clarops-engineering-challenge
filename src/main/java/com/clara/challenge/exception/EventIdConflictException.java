package com.clara.challenge.exception;

public class EventIdConflictException extends RuntimeException {

  public EventIdConflictException(String eventId, String ownerTraceId) {
    super("eventId " + eventId + " was already received for trace " + ownerTraceId);
  }
}
