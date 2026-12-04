package com.clara.challenge.mapper;

import com.clara.challenge.model.dto.EventRequest;
import com.clara.challenge.model.dto.TraceStatusResponse;
import com.clara.challenge.model.entity.TraceEntity;
import com.clara.challenge.model.entity.TraceEventEntity;
import com.clara.challenge.model.enums.TraceStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TraceMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "trace", ignore = true)
  @Mapping(target = "receivedAt", ignore = true)
  @Mapping(target = "outcome", ignore = true)
  @Mapping(target = "finalEvent", expression = "java(request.finalEventOrDefault())")
  TraceEventEntity toEventEntity(EventRequest request);

  @Mapping(target = "status", source = "status")
  TraceStatusResponse toStatusResponse(TraceEntity trace, TraceStatus status);
}
