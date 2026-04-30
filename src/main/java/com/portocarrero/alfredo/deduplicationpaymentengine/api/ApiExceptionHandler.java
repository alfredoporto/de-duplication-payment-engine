package com.portocarrero.alfredo.deduplicationpaymentengine.api;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.time.Clock;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {
   private final Clock clock;

   public ApiExceptionHandler(Clock clock) {
      this.clock = clock;
   }

   @ExceptionHandler(MethodArgumentNotValidException.class)
   ResponseEntity<ErrorResponse> validationError(MethodArgumentNotValidException ex) {
      var details = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> "%s %s".formatted(error.getField(), error.getDefaultMessage()))
            .toList();
      return error(HttpStatus.BAD_REQUEST, "Validation failed", details);
   }

   @ExceptionHandler(HttpMessageNotReadableException.class)
   ResponseEntity<ErrorResponse> unreadableJson(HttpMessageNotReadableException ex) {
      return error(HttpStatus.BAD_REQUEST, "Malformed request body", List.of("Request JSON is invalid"));
   }

   @ExceptionHandler({IllegalArgumentException.class, MultipartException.class})
   ResponseEntity<ErrorResponse> badRequest(RuntimeException ex) {
      return error(HttpStatus.BAD_REQUEST, "Bad request", List.of(safeMessage(ex)));
   }

   @ExceptionHandler(MaxUploadSizeExceededException.class)
   ResponseEntity<ErrorResponse> maxUploadExceeded(MaxUploadSizeExceededException ex) {
      return error(HttpStatus.BAD_REQUEST, "File too large", List.of("Uploaded file exceeds the configured limit"));
   }

   @ExceptionHandler(Exception.class)
   ResponseEntity<ErrorResponse> unexpected(Exception ex) {
      return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", List.of("Unexpected processing failure"));
   }

   private ResponseEntity<ErrorResponse> error(HttpStatus status, String error, List<String> details) {
      return ResponseEntity.status(status)
            .body(new ErrorResponse(clock.instant(), status.value(), error, details));
   }

   private String safeMessage(RuntimeException ex) {
      return ex.getMessage() == null || ex.getMessage().isBlank() ? "Invalid request" : ex.getMessage();
   }
}
