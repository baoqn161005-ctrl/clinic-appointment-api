package com.clinic.clinic_appointment_api.dto;

import java.time.Instant;

public record TimeSlotResponse(
    Instant startTime,
    Instant endTime
) {}
