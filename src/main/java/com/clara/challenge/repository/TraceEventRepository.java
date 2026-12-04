package com.clara.challenge.repository;

import com.clara.challenge.model.entity.TraceEventEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TraceEventRepository extends JpaRepository<TraceEventEntity, UUID> {

  @Query("select e.trace.traceId from TraceEventEntity e where e.eventId = :eventId")
  Optional<String> findTraceIdByEventId(@Param("eventId") String eventId);
}
