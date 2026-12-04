package com.clara.challenge.exception;

public class TraceNotFoundException extends RuntimeException {

  public TraceNotFoundException(String traceId) {
    super("Trace " + traceId + " not found");
  }
}
