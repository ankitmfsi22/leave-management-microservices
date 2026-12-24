package com.mindfire.leavemanagement.employeeservice.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        String correlationId,
        List<FieldViolation> fieldErrors) {

    public static ErrorResponse of(
            HttpStatus status, String message, String path, String correlationId, List<FieldViolation> fieldErrors) {
        return new ErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), message, path, correlationId, fieldErrors);
    }

    public record FieldViolation(String field, String message) {}
}
