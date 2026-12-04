package com.clara.challenge.repository;

import com.clara.challenge.model.entity.HealthEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HealthRepository extends JpaRepository<HealthEntity, Long> {}
