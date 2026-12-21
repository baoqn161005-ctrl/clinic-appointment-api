package com.clinic.clinic_appointment_api.exception;

// Mã 409 - trùng giờ / sai trạng thái
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
