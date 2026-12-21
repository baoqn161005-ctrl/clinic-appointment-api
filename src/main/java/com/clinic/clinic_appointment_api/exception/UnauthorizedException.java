package com.clinic.clinic_appointment_api.exception;

// Mã 401 - sai tài khoản hoặc mật khẩu
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) { super(message); }
}
