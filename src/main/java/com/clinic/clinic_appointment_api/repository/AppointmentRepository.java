package com.clinic.clinic_appointment_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import com.clinic.clinic_appointment_api.entity.Appointment;
import com.clinic.clinic_appointment_api.entity.AppointmentStatus;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientIdOrderByStartTimeDesc(Long patientId);

    // Kiểm tra trùng giờ khi đặt lịch mới (chỉ xét đơn còn hiệu lực)
    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.doctor.id = :doctorId
          AND a.status IN :activeStatuses
          AND a.startTime < :endTime
          AND a.endTime > :startTime
    """)
    boolean existsOverlapping(
        @Param("doctorId") Long doctorId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime,
        @Param("activeStatuses") Collection<AppointmentStatus> activeStatuses
    );

    // Kiểm tra trùng giờ khi đổi lịch (loại trừ chính ID của đơn đang đổi)
    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.doctor.id = :doctorId
          AND a.id <> :excludeId
          AND a.status IN :activeStatuses
          AND a.startTime < :endTime
          AND a.endTime > :startTime
    """)
    boolean existsOverlappingExcludingId(
        @Param("doctorId") Long doctorId,
        @Param("excludeId") Long excludeId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime,
        @Param("activeStatuses") Collection<AppointmentStatus> activeStatuses
    );

    // Lấy các đơn đang chiếm chỗ giao với khoảng thời gian trong ngày (sắp theo giờ bắt đầu)
    @Query("""
        SELECT a FROM Appointment a
        WHERE a.doctor.id = :doctorId
          AND a.status IN :activeStatuses
          AND a.startTime < :dayEnd
          AND a.endTime > :dayStart
        ORDER BY a.startTime ASC
    """)
    List<Appointment> findActiveInRange(
        @Param("doctorId") Long doctorId,
        @Param("dayStart") Instant dayStart,
        @Param("dayEnd") Instant dayEnd,
        @Param("activeStatuses") Collection<AppointmentStatus> activeStatuses
    );

    List<Appointment> findAllByOrderByStartTimeDesc();
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Appointment a
        SET a.status = :expiredStatus, a.expiresAt = null, a.updatedAt = :now
        WHERE a.status = :pendingStatus
        AND a.expiresAt IS NOT NULL
        AND a.expiresAt <= :now
    """)
    int expirePendingAppointments(
        @Param("pendingStatus") AppointmentStatus pendingStatus,
        @Param("expiredStatus") AppointmentStatus expiredStatus,
        @Param("now") Instant now
    );
}
