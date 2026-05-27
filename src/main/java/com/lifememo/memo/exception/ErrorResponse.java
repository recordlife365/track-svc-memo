package com.lifememo.memo.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.servlet.http.HttpServletRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        List<FieldError> details,
        String path,
        String traceId
) {
    public record FieldError(String field, String issue) {}

    public static ErrorResponse of(int status, String error, String message, HttpServletRequest req) {
        return new ErrorResponse(
                OffsetDateTime.now(), status, error, message, null,
                req.getRequestURI(), UUID.randomUUID().toString().replace("-", ""));
    }

    public static ErrorResponse of(int status, String error, String message,
                                   List<FieldError> details, HttpServletRequest req) {
        return new ErrorResponse(
                OffsetDateTime.now(), status, error, message, details,
                req.getRequestURI(), UUID.randomUUID().toString().replace("-", ""));
    }
}
