package com.clara.challenge.repository;

import com.clara.challenge.model.entity.TraceEntity;
import jakarta.persistence.LockModeType;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TraceRepository extends JpaRepository<TraceEntity, UUID> {

  /** Returns null when the trace does not exist. */
  TraceEntity findByTraceId(String traceId);

  /**
   * Same lookup, but locks the row (SELECT ... FOR UPDATE) until the transaction ends, so events of
   * the same trace are processed one at a time. Returns null when the trace does not exist.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select t from TraceEntity t where t.traceId = :traceId")
  TraceEntity findByTraceIdForUpdate(@Param("traceId") String traceId);
}
