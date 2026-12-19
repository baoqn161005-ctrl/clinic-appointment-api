package com.clinic.clinic_appointment_api.dto;

import jakarta.validation.constraints.Size;

// Tất cả các trường đều được phép bỏ trống (null = giữ nguyên giá trị cũ)
public record UpdateDoctorRequest(
    @Size(max = 100)
    String fullName,

    @Size(max = 100)
    String specialty,

    @Size(max = 20)
    String roomNumber,

    Boolean active
) {}
