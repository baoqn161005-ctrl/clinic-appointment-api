package com.clinic.clinic_appointment_api.exception;

// Mã 404 - không tìm thấy
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}
