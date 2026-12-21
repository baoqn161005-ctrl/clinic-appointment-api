package com.clinic.clinic_appointment_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateAppointmentRequest(
    @NotNull(message = "Thiếu mã bác sĩ")
    Long doctorId,

    @NotBlank(message = "Vui lòng nhập lý do khám")
    @Size(max = 255)
    String reason,

    @NotNull(message = "Thiếu giờ bắt đầu")
    Instant startTime,

    @NotNull(message = "Thiếu giờ kết thúc")
    Instant endTime
) {}