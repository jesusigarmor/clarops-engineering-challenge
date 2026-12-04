package com.clara.challenge.service;

import com.clara.challenge.model.entity.HealthEntity;
import com.clara.challenge.repository.HealthRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class HealthService {

  private final HealthRepository healthRepository;

  public String getMessage() {
    return healthRepository.findAll().stream()
        .findFirst()
        .map(HealthEntity::getMessage)
        .orElse("unavailable");
  }
}
