package com.clinic.clinic_appointment_api.exception;

// Mã 400 - yêu cầu không hợp lệ
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
