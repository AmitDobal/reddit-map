package com.zeref.mapofreddit.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Standard API response wrapper")
public class ApiResponseDto<T> {

    @Schema(description = "Indicates if the request was successful", example = "true")
    private boolean success;

    @Schema(description = "Response data payload")
    private T data;

    @Schema(description = "Error details if the request failed")
    private ErrorResponseDto error;

    public static <T> ApiResponseDto<T> success(T data) {
        return new ApiResponseDto<>(true, data, null);
    }

    public static <T> ApiResponseDto<T> error(String code, String message) {
        ErrorResponseDto error = new ErrorResponseDto(code, message);
        return new ApiResponseDto<>(false, null, error);
    }

    public static <T> ApiResponseDto<T> error(String code, String message, Object details) {
        ErrorResponseDto error = new ErrorResponseDto(code, message, details);
        return new ApiResponseDto<>(false, null, error);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Error response details")
    public static class ErrorResponseDto {
        @Schema(description = "Error code", example = "RESOURCE_NOT_FOUND")
        private String code;

        @Schema(description = "Error message", example = "Subreddit not found with name: programming")
        private String message;

        @Schema(description = "Additional error details")
        private Object details;

        public ErrorResponseDto(String code, String message) {
            this.code = code;
            this.message = message;
            this.details = null;
        }
    }
}
