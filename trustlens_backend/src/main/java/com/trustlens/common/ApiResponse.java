package com.trustlens.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        Instant timestamp,
        String correlationId
) {
    public static <T> ApiResponse<T> success(T data, String message) {
        return new ApiResponse<>(true, message, data, Instant.now(), CorrelationContext.getCorrelationId());
    }

    public static <T> ApiResponse<T> success(T data) {
        return success(data, "Operation completed successfully");
    }

    public static <T> ApiResponse<T> failure(String message) {
        return new ApiResponse<>(false, message, null, Instant.now(), CorrelationContext.getCorrelationId());
    }

    public static <T> ApiResponse<T> failure(String message, String correlationId) {
        return new ApiResponse<>(false, message, null, Instant.now(), correlationId);
    }
}
