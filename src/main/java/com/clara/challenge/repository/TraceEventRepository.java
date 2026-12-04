package com.clara.challenge.repository;

import com.clara.challenge.model.entity.TraceEventEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TraceEventRepository extends JpaRepository<TraceEventEntity, UUID> {

  /** Returns null when the eventId was never received. */
  TraceEventEntity findByEventId(String eventId);
}
