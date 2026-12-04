package com.clara.challenge.model.dto;

import com.clara.challenge.model.enums.EventOutcome;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventResponse {

  private String eventId;
  private String traceId;
  private EventOutcome outcome;
}
