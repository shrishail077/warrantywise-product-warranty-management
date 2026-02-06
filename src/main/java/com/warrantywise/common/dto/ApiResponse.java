package com.warrantywise.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/**
 * Standard API response envelope returned by all REST endpoints.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        Map<String, String> errors,
        OffsetDateTime timestamp
) {

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null, OffsetDateTime.now(ZoneOffset.UTC));
    }

    public static <T> ApiResponse<T> ok(T data) {
        return ok("Success", data);
    }

    public static ApiResponse<Void> error(String message) {
        return new ApiResponse<>(false, message, null, null, OffsetDateTime.now(ZoneOffset.UTC));
    }

    public static ApiResponse<Void> validationError(String message, Map<String, String> fieldErrors) {
        return new ApiResponse<>(false, message, null, fieldErrors, OffsetDateTime.now(ZoneOffset.UTC));
    }
}
