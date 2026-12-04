package com.clara.challenge.repository;

import com.clara.challenge.model.entity.TraceEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TraceRepository extends JpaRepository<TraceEntity, UUID> {

  /** Returns null when the trace does not exist. */
  TraceEntity findByTraceId(String traceId);
}
