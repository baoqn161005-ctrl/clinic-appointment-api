package com.clinic.clinic_appointment_api.dto;

import com.clinic.clinic_appointment_api.entity.Doctor;
import java.time.Instant;

public record DoctorResponse(
    Long id,
    String fullName,
    String specialty,
    String roomNumber,
    boolean active,
    Instant createdAt
) {
    public static DoctorResponse from(Doctor doctor) {
        return new DoctorResponse(
            doctor.getId(),
            doctor.getFullName(),
            doctor.getSpecialty(),
            doctor.getRoomNumber(),
            doctor.isActive(),
            doctor.getCreatedAt()
        );
    }
}
