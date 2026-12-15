package com.hnv.racodesk.common.exception;

import com.hnv.racodesk.common.response.ErrorResponse;
import com.hnv.racodesk.common.response.ErrorResponse.FieldError;
import jakarta.validation.ConstraintViolationException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final Clock clock;

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        return build(e.getErrorCode(), e.getMessage(), e.getFieldErrors(), e.getDetails());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(MethodArgumentNotValidException e) {
        List<FieldError> errors = e.getBindingResult().getFieldErrors().stream()
                .map(f -> new FieldError(f.getField(), f.getDefaultMessage()))
                .toList();
        return build(ErrorCode.VALIDATION_ERROR, null, errors, null);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException e) {
        List<FieldError> errors = e.getConstraintViolations().stream()
                .map(v -> new FieldError(v.getPropertyPath().toString(), v.getMessage()))
                .toList();
        return build(ErrorCode.VALIDATION_ERROR, null, errors, null);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception e) {
        log.debug("Bad request: {}", e.getMessage());
        return build(ErrorCode.VALIDATION_ERROR, "Yêu cầu không hợp lệ", List.of(), null);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(ObjectOptimisticLockingFailureException e) {
        return build(ErrorCode.CONCURRENT_UPDATE, null, List.of(), null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException e) {
        String c = ConstraintNames.of(e);
        ErrorCode code = null;
        if (c != null) {
            code = switch (c) {
                case ConstraintNames.USERS_EMAIL -> ErrorCode.EMAIL_EXISTS;
                case ConstraintNames.USERS_PHONE -> ErrorCode.PHONE_EXISTS;
                case ConstraintNames.USERS_CODE -> ErrorCode.CONCURRENT_UPDATE;
                case ConstraintNames.TEACHERS_EMAIL -> ErrorCode.TEACHER_EMAIL_EXISTS;
                case ConstraintNames.FK_CLASSES_TEACHER -> ErrorCode.TEACHER_HAS_CLASSES;
                case ConstraintNames.COURSES_CODE -> ErrorCode.COURSE_CODE_EXISTS;
                case ConstraintNames.CLASSES_CODE -> ErrorCode.CLASS_CODE_EXISTS;
                case ConstraintNames.REGISTRATION_ACTIVE -> ErrorCode.ALREADY_REGISTERED;
                case ConstraintNames.CLASSES_COUNT -> ErrorCode.CLASS_FULL;
                case ConstraintNames.FK_REGISTRATIONS_CLASS -> ErrorCode.CLASS_HAS_REGISTRATIONS;
                case ConstraintNames.FK_CLASSES_COURSE -> ErrorCode.COURSE_HAS_CLASSES;
                default -> null;
            };
        }
        if (code == null) {
            log.error("Vi phạm ràng buộc dữ liệu chưa được ánh xạ: {}", c, e);
            code = ErrorCode.INTERNAL_ERROR;
        }
        return build(code, null, List.of(), null);
    }

    /** Để Spring Security xử lý 403 qua RestAccessDeniedHandler. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException e) {
        return build(ErrorCode.FORBIDDEN, null, List.of(), null);
    }

    /** Đường dẫn không tồn tại: 404 thay vì rơi vào handler chung (500). */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException e) {
        return build(ErrorCode.NOT_FOUND, null, List.of(), null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return build(ErrorCode.METHOD_NOT_ALLOWED, null, List.of(), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception e) {
        log.error("Lỗi không xác định", e);
        return build(ErrorCode.INTERNAL_ERROR, null, List.of(), null);
    }

    private ResponseEntity<ErrorResponse> build(ErrorCode code, String message, List<FieldError> fieldErrors,
                                                Object details) {
        ErrorResponse body = new ErrorResponse(false, code.name(),
                message != null ? message : code.getDefaultMessage(),
                fieldErrors, details, OffsetDateTime.now(clock));
        return ResponseEntity.status(code.getStatus()).body(body);
    }
}
