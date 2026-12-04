package com.clara.challenge.exception;

import lombok.Getter;

@Getter
public class TraceNotFoundException extends RuntimeException {

  private final String traceId;

  public TraceNotFoundException(String traceId) {
    super("Trace " + traceId + " not found");
    this.traceId = traceId;
  }
}
