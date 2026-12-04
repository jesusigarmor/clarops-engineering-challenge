package com.clara.challenge.model.dto;

import com.clara.challenge.model.enums.EventResult;
import com.clara.challenge.model.enums.TraceStatus;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TraceStatusResponse {

  private String traceId;
  private TraceStatus status;
  private String lastEventName;
  private EventResult lastEventResult;
  private String nextExpectedEvent;
  private Instant nextExpectedBefore;
  private int eventsReceived;
}
