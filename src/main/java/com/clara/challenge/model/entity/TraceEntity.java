package com.clara.challenge.model.entity;

import com.clara.challenge.model.enums.EventResult;
import com.clara.challenge.model.enums.TraceStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(schema = "clarops_challenge_schema", name = "trace")
public class TraceEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "trace_id", nullable = false, updatable = false)
  private String traceId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private TraceStatus status;

  @Column(name = "last_event_name", nullable = false)
  private String lastEventName;

  @Enumerated(EnumType.STRING)
  @Column(name = "last_event_result", nullable = false)
  private EventResult lastEventResult;

  @Column(name = "next_expected_event")
  private String nextExpectedEvent;

  @Column(name = "next_expected_before")
  private Instant nextExpectedBefore;

  @Column(name = "events_received", nullable = false)
  private int eventsReceived;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Builder.Default
  @OneToMany(mappedBy = "trace", cascade = CascadeType.ALL)
  @OrderBy("receivedAt")
  private List<TraceEventEntity> events = new ArrayList<>();
}
