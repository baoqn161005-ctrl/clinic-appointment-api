package com.clinic.clinic_appointment_api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Họ tên không được để trống") @Size(max = 100) String fullName,
    @NotBlank(message = "Email không được để trống") @Email(message = "Email sai định dạng") String email,
    @NotBlank(message = "Mật khẩu không được để trống") @Size(min = 6, max = 100) String password
) {}
