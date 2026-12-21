package com.clinic.clinic_appointment_api.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import com.clinic.clinic_appointment_api.entity.AppointmentStatus;
import com.clinic.clinic_appointment_api.repository.AppointmentRepository;

@Component
public class AppointmentExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(AppointmentExpirationJob.class);
    private final AppointmentRepository appointmentRepository;

    public AppointmentExpirationJob(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @Scheduled(fixedRate = 60_000) // Chạy định kỳ mỗi 60 giây
    @Transactional
    public void releaseExpiredHolds() {
        int updated = appointmentRepository.expirePendingAppointments(
            AppointmentStatus.PENDING,
            AppointmentStatus.EXPIRED,
            Instant.now()
        );
        if (updated > 0) {
            log.info("Đã tự hủy {} lịch khám quá hạn giữ chỗ 15 phút", updated);
        }
    }
}
