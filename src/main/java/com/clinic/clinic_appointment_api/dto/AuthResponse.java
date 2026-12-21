package com.clinic.clinic_appointment_api.dto;

import com.clinic.clinic_appointment_api.entity.Role;

public record AuthResponse(
    String accessToken,
    Long userId,
    String fullName,
    String email,
    Role role
) {}
