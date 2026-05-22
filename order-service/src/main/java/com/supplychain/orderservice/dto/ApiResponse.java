package com.supplychain.orderservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Generic API response wrapper for all endpoints.
 * Provides a consistent envelope structure with success flag, data payload, and message.
 *
 * @param <T> the type of data payload
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private T data;
    private String message;
    private LocalDateTime timestamp;

    /**
     * Creates a successful response with data payload.
     *
     * @param data the data payload
     * @param <T>  the type of data
     * @return an ApiResponse indicating success
     */
    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Creates a successful response with data payload and a custom message.
     *
     * @param data    the data payload
     * @param message a descriptive message
     * @param <T>     the type of data
     * @return an ApiResponse indicating success with a message
     */
    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Creates an error response with a message and no data.
     *
     * @param message the error message
     * @param <T>     the type of data (will be null)
     * @return an ApiResponse indicating failure
     */
    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
