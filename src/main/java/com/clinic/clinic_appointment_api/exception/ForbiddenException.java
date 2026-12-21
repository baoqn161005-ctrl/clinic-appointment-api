package com.clinic.clinic_appointment_api.exception;

// Mã 403 - không có quyền
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
