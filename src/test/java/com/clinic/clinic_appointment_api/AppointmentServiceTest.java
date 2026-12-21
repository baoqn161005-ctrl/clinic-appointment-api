package com.clinic.clinic_appointment_api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.clinic.clinic_appointment_api.dto.AppointmentResponse;
import com.clinic.clinic_appointment_api.dto.CreateAppointmentRequest;
import com.clinic.clinic_appointment_api.dto.TimeSlotResponse;
import com.clinic.clinic_appointment_api.entity.Appointment;
import com.clinic.clinic_appointment_api.entity.AppointmentStatus;
import com.clinic.clinic_appointment_api.entity.Doctor;
import com.clinic.clinic_appointment_api.entity.Role;
import com.clinic.clinic_appointment_api.entity.User;
import com.clinic.clinic_appointment_api.exception.BadRequestException;
import com.clinic.clinic_appointment_api.exception.ConflictException;
import com.clinic.clinic_appointment_api.repository.AppointmentRepository;
import com.clinic.clinic_appointment_api.repository.DoctorRepository;
import com.clinic.clinic_appointment_api.repository.UserRepository;
import com.clinic.clinic_appointment_api.service.AppointmentService;


@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private AppointmentService appointmentService;

    private Doctor activeDoctor;
    private User patient;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        futureDate = LocalDate.now(VN).plusDays(5);
        activeDoctor = new Doctor("BS. Test", "Nội khoa", "P.101", true);
        ReflectionTestUtils.setField(activeDoctor, "id", 1L);

        patient = new User("Bệnh nhân Test", "test@clinic.local", "hash", Role.PATIENT);
        ReflectionTestUtils.setField(patient, "id", 2L);
    }

    @Test
    void create_shouldRejectEndBeforeStart() {
        Instant start = futureDate.atTime(10, 0).atZone(VN).toInstant();
        Instant end = futureDate.atTime(9, 0).atZone(VN).toInstant();

        assertThrows(BadRequestException.class, () ->
            appointmentService.create(new CreateAppointmentRequest(1L, "Khám", start, end), 2L));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void create_shouldRejectInactiveDoctor() {
        activeDoctor.setActive(false);
        Instant start = futureDate.atTime(9, 0).atZone(VN).toInstant();
        Instant end = start.plus(Duration.ofHours(1));

        when(doctorRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(activeDoctor));

        assertThrows(ConflictException.class, () ->
            appointmentService.create(new CreateAppointmentRequest(1L, "Khám", start, end), 2L));
    }

    @Test
    void create_shouldRejectOverlappingSlot() {
        Instant start = futureDate.atTime(9, 30).atZone(VN).toInstant();
        Instant end = futureDate.atTime(10, 30).atZone(VN).toInstant();

        when(doctorRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(activeDoctor));
        when(userRepository.findById(2L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.existsOverlapping(eq(1L), eq(start), eq(end), any())).thenReturn(true);

        assertThrows(ConflictException.class, () ->
            appointmentService.create(new CreateAppointmentRequest(1L, "Khám", start, end), 2L));
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void create_shouldSavePendingWhenNoOverlap() {
        Instant start = futureDate.atTime(10, 0).atZone(VN).toInstant();
        Instant end = futureDate.atTime(11, 0).atZone(VN).toInstant();

        when(doctorRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(activeDoctor));
        when(userRepository.findById(2L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.existsOverlapping(eq(1L), eq(start), eq(end), any())).thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 10L);
            return a;
        });

        AppointmentResponse res = appointmentService.create(
            new CreateAppointmentRequest(1L, "Khám tổng quát", start, end), 2L);

        assertEquals(AppointmentStatus.PENDING, res.status());
        assertNotNull(res.expiresAt());
    }

    @Test
    void getAvailableSlots_shouldSplitDayAroundBookedAppointment() {
        Appointment booked = new Appointment();
        booked.setStartTime(futureDate.atTime(9, 0).atZone(VN).toInstant());
        booked.setEndTime(futureDate.atTime(10, 0).atZone(VN).toInstant());

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(activeDoctor));
        when(appointmentRepository.findActiveInRange(eq(1L), any(), any(), any())).thenReturn(List.of(booked));

        List<TimeSlotResponse> slots = appointmentService.getAvailableSlots(1L, futureDate);

        assertEquals(2, slots.size());
        assertEquals(futureDate.atTime(8, 0).atZone(VN).toInstant(), slots.get(0).startTime());
        assertEquals(futureDate.atTime(9, 0).atZone(VN).toInstant(), slots.get(0).endTime());
        assertEquals(futureDate.atTime(10, 0).atZone(VN).toInstant(), slots.get(1).startTime());
        assertEquals(futureDate.atTime(17, 0).atZone(VN).toInstant(), slots.get(1).endTime());
    }
}
