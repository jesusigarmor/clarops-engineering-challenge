package com.clara.challenge.controller;

import com.clara.challenge.model.dto.TraceStatusResponse;
import com.clara.challenge.service.TraceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TraceController {

  private final TraceService traceService;

  @GetMapping("/traces/{traceId}/status")
  public TraceStatusResponse getStatus(@PathVariable String traceId) {
    return traceService.getStatus(traceId);
  }
}
