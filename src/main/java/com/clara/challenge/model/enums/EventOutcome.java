package com.clara.challenge.model.enums;

/** What the watchdog did with a received event. DUPLICATE is a response value only. */
public enum EventOutcome {
  APPLIED,
  DUPLICATE,
  REJECTED_UNEXPECTED,
  REJECTED_LATE,
  REJECTED_TRACE_CLOSED
}
