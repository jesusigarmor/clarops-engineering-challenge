package com.clara.challenge.exception;

import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(TraceNotFoundException.class)
  public ResponseEntity<String> handleTraceNotFound(TraceNotFoundException ex) {
    return reason(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  @ExceptionHandler({EventRejectedException.class, EventIdConflictException.class})
  public ResponseEntity<String> handleConflict(RuntimeException ex) {
    return reason(HttpStatus.CONFLICT, ex.getMessage());
  }

  // A unique key (trace_id or event_id) taken by a concurrent request. Spring translates the
  // database error into DuplicateKeyException; any other integrity error falls through to 500.
  @ExceptionHandler(DuplicateKeyException.class)
  public ResponseEntity<String> handleConcurrentWrite(DuplicateKeyException ex) {
    log.warn("Conflicting concurrent write: {}", ex.getMostSpecificCause().getMessage());
    return reason(HttpStatus.CONFLICT, "Conflicting concurrent write, retry the event");
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<String> handleInvalidEvent(MethodArgumentNotValidException ex) {
    String reasons =
        ex.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .collect(Collectors.joining("; "));
    return reason(HttpStatus.BAD_REQUEST, "Invalid event: " + reasons);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<String> handleMalformedBody(HttpMessageNotReadableException ex) {
    return reason(HttpStatus.BAD_REQUEST, "Malformed request body");
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<String> handleUnexpected(Exception ex) {
    if (ex instanceof ErrorResponse springMvcError) {
      return reason(springMvcError.getStatusCode(), ex.getMessage());
    }
    log.error("Unexpected error", ex);
    return reason(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error, please retry later");
  }

  private static ResponseEntity<String> reason(HttpStatusCode status, String message) {
    return ResponseEntity.status(status).contentType(MediaType.TEXT_PLAIN).body(message);
  }
}
