package com.hnv.racodesk.common.exception;

import com.hnv.racodesk.common.response.ErrorResponse.FieldError;
import java.util.List;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    /** Dữ liệu kèm theo lỗi (vd: danh sách lớp bị trùng lịch). */
    private final transient Object details;
    private final transient List<FieldError> fieldErrors;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage(), null, List.of());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, null, List.of());
    }

    public BusinessException(ErrorCode errorCode, String message, Object details) {
        this(errorCode, message, details, List.of());
    }

    private BusinessException(ErrorCode errorCode, String message, Object details, List<FieldError> fieldErrors) {
        super(message);
        this.errorCode = errorCode;
        this.details = details;
        this.fieldErrors = fieldErrors;
    }

    /** Lỗi VALIDATION_ERROR gắn với một trường cụ thể. */
    public static BusinessException validation(String field, String message) {
        return new BusinessException(ErrorCode.VALIDATION_ERROR, ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
                null, List.of(new FieldError(field, message)));
    }
}
