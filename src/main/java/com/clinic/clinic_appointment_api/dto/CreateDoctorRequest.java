package com.clinic.clinic_appointment_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDoctorRequest(
    @NotBlank(message = "Tên bác sĩ không được để trống")
    @Size(max = 100)
    String fullName,

    @NotBlank(message = "Chuyên khoa không được để trống")
    @Size(max = 100)
    String specialty,

    @Size(max = 20)
    String roomNumber
) {}
