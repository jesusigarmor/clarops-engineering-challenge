package com.clara.challenge.repository;

import com.clara.challenge.model.entity.TraceEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TraceRepository extends JpaRepository<TraceEntity, UUID> {

  Optional<TraceEntity> findByTraceId(String traceId);
}
