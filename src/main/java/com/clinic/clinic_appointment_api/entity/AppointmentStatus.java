package com.clinic.clinic_appointment_api.entity;

public enum AppointmentStatus {
    PENDING,   // Vừa đặt, chờ xác nhận trong 15 phút
    CONFIRMED, // Đã chốt lịch
    CANCELLED, // Người đặt hoặc quản lý đã hủy
    EXPIRED    // Quá 15 phút chưa xác nhận, tự hủy
}
