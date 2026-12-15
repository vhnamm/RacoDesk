package com.hnv.racodesk.common.response;

import java.time.OffsetDateTime;
import java.util.List;

public record ErrorResponse(
        boolean success,
        String code,
        String message,
        List<FieldError> fieldErrors,
        Object details,
        OffsetDateTime timestamp) {

    public record FieldError(String field, String message) {}
}
