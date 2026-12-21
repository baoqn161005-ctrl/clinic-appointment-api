package com.clinic.clinic_appointment_api.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleBadRequest(BadRequestException ex) {
        return build(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage(), Map.of());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiErrorResponse> handleForbidden(ForbiddenException ex) {
        return build(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage(), Map.of());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), Map.of());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(ConflictException ex) {
        return build(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), Map.of());
    }

    // Bắt lỗi bỏ trống hoặc vượt giới hạn từ @Valid trên DTO
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            String msg = err.getDefaultMessage() != null ? err.getDefaultMessage() : "Giá trị không hợp lệ";
            fieldErrors.putIfAbsent(err.getField(), msg);
        }
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Dữ liệu gửi lên chưa hợp lệ", fieldErrors);
    }

    // Bắt lỗi gõ sai định dạng JSON (ví dụ ngày giờ thiếu chữ Z ở cuối)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidJson(HttpMessageNotReadableException ex) {
        return build(
            HttpStatus.BAD_REQUEST,
            "INVALID_FORMAT",
            "Định dạng JSON hoặc ngày giờ không hợp lệ (dùng dạng UTC ví dụ: 2026-12-22T02:00:00Z)",
            Map.of()
        );
    }

    // Bắt lỗi sai định dạng tham số trên đường dẫn (ví dụ ?date=abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(
            HttpStatus.BAD_REQUEST,
            "INVALID_PARAMETER",
            "Tham số '" + ex.getName() + "' sai định dạng",
            Map.of()
        );
    }

    private ResponseEntity<ApiErrorResponse> build(
            HttpStatus status, String error, String message, Map<String, String> fieldErrors) {
        ApiErrorResponse body = new ApiErrorResponse(Instant.now(), status.value(), error, message, fieldErrors);
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(UnauthorizedException ex) {
        return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage(), Map.of());
    }

    // Import thêm: org.springframework.dao.DataIntegrityViolationException; java.sql.SQLException;

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        Throwable cause = ex;
        while (cause != null) {
            if (cause instanceof SQLException sqlEx && "23P01".equals(sqlEx.getSQLState())) {
                return build(HttpStatus.CONFLICT, "BOOKING_CONFLICT",
                    "Bác sĩ đã có lịch khám trong khung giờ này", Map.of());
            }
            cause = cause.getCause();
        }
        return build(HttpStatus.CONFLICT, "DATA_CONFLICT",
            "Dữ liệu bị trùng hoặc vi phạm ràng buộc hệ thống", Map.of());
    }
}
