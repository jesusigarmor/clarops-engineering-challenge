package com.clara.challenge.model.dto;

import com.clara.challenge.model.enums.EventResult;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventRequest {

  @NotBlank
  @Size(max = 128)
  private String eventId;

  @NotBlank
  @Size(max = 128)
  private String traceId;

  @NotBlank
  @Size(max = 100)
  private String eventName;

  @NotNull private EventResult result;

  @NotNull private Instant occurredAt;

  @Size(max = 100)
  private String nextExpectedEvent;

  @Positive private Integer nextEventTtlSeconds;

  private Boolean finalEvent;

  private Map<String, Object> metadata;

  @AssertTrue(message = "nextExpectedEvent and nextEventTtlSeconds must be provided together")
  public boolean isExpectationComplete() {
    return (nextExpectedEvent == null) == (nextEventTtlSeconds == null)
        && (nextExpectedEvent == null || !nextExpectedEvent.isBlank());
  }

  @AssertTrue(message = "a final event cannot define nextExpectedEvent")
  public boolean isFinalEventWithoutNext() {
    return !finalEventOrDefault() || nextExpectedEvent == null;
  }

  public boolean finalEventOrDefault() {
    return Boolean.TRUE.equals(finalEvent);
  }
}
