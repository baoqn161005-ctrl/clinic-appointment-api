package com.clinic.clinic_appointment_api.dto;

import java.time.Instant;
import com.clinic.clinic_appointment_api.entity.Appointment;
import com.clinic.clinic_appointment_api.entity.AppointmentStatus;

public record AppointmentResponse(
    Long id,
    Long doctorId,
    String doctorName,
    Long patientId,
    String patientName,
    String reason,
    Instant startTime,
    Instant endTime,
    AppointmentStatus status,
    Instant expiresAt,
    Instant createdAt,
    Instant updatedAt
) {
    public static AppointmentResponse from(Appointment a) {
        return new AppointmentResponse(
            a.getId(),
            a.getDoctor().getId(),
            a.getDoctor().getFullName(),
            a.getPatient().getId(),
            a.getPatient().getFullName(),
            a.getReason(),
            a.getStartTime(),
            a.getEndTime(),
            a.getStatus(),
            a.getExpiresAt(),
            a.getCreatedAt(),
            a.getUpdatedAt()
        );
    }
}
