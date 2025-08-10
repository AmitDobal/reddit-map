package com.zeref.mapofreddit.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private boolean success;
    private T data;
    private ErrorResponse error;

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        ErrorResponse error = new ErrorResponse(code, message);
        return new ApiResponse<>(false, null, error);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorResponse {
        private String code;
        private String message;
        private Object details;

        public ErrorResponse(String code, String message) {
            this.code = code;
            this.message = message;
            this.details = null;
        }
    }
}
