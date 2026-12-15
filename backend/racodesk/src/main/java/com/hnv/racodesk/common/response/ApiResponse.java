package com.hnv.racodesk.common.response;

import java.util.List;

public record ApiResponse<T>(boolean success, T data, List<Warning> warnings) {

    public record Warning(String code, String message, Object details) {}

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, List.of());
    }

    public static <T> ApiResponse<T> ok(T data, List<Warning> warnings) {
        return new ApiResponse<>(true, data, warnings == null ? List.of() : warnings);
    }
}
