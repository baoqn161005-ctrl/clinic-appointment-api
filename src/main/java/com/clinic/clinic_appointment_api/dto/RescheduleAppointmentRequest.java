package com.clinic.clinic_appointment_api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record RescheduleAppointmentRequest(
    @NotNull(message = "Thiếu mã bệnh nhân")
    Long patientId,

    @NotNull(message = "Thiếu giờ bắt đầu mới")
    Instant startTime,

    @NotNull(message = "Thiếu giờ kết thúc mới")
    Instant endTime,

    @Size(max = 255)
    String reason // Bỏ trống nếu giữ nguyên lý do cũ
) {}
