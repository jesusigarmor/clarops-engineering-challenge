package com.clara.challenge.repository;

import com.clara.challenge.model.entity.TraceEventEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TraceEventRepository extends JpaRepository<TraceEventEntity, UUID> {

  /** Returns the traceId that owns the eventId, or null when the eventId was never received. */
  @Query("select e.trace.traceId from TraceEventEntity e where e.eventId = :eventId")
  String findTraceIdByEventId(@Param("eventId") String eventId);
}
