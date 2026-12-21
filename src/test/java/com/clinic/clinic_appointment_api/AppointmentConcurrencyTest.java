package com.clinic.clinic_appointment_api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

import com.clinic.clinic_appointment_api.dto.CreateAppointmentRequest;
import com.clinic.clinic_appointment_api.entity.AppointmentStatus;
import com.clinic.clinic_appointment_api.entity.Doctor;
import com.clinic.clinic_appointment_api.entity.Role;
import com.clinic.clinic_appointment_api.entity.User;
import com.clinic.clinic_appointment_api.exception.ConflictException;
import com.clinic.clinic_appointment_api.repository.AppointmentRepository;
import com.clinic.clinic_appointment_api.repository.DoctorRepository;
import com.clinic.clinic_appointment_api.repository.UserRepository;
import com.clinic.clinic_appointment_api.service.AppointmentService;

@SpringBootTest
class AppointmentConcurrencyTest {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired private AppointmentService appointmentService;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private UserRepository userRepository;

    private Long testDoctorId;
    private Long testPatientId;

    @BeforeEach
    void setUp() {
        Doctor doctor = doctorRepository.save(new Doctor("BS. Concurrency Test", "Nội khoa", "P.999", true));
        User patient = userRepository.save(new User(
            "Patient Test",
            "concurrency-" + UUID.randomUUID() + "@test.local",
            "encoded-hash",
            Role.PATIENT
        ));
        testDoctorId = doctor.getId();
        testPatientId = patient.getId();
    }

    @AfterEach
    void tearDown() {
        // Xóa dữ liệu test theo thứ tự bảng con trước, bảng cha sau
        appointmentRepository.deleteAll(appointmentRepository.findByPatientIdOrderByStartTimeDesc(testPatientId));
        doctorRepository.deleteById(testDoctorId);
        userRepository.deleteById(testPatientId);
    }

    @Test
    void tenConcurrentBookingsForSameSlot_onlyOneShouldSucceed() throws InterruptedException {
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        List<Throwable> unexpectedErrors = Collections.synchronizedList(new ArrayList<>());

        Instant start = LocalDate.now(VN).plusDays(7).atTime(9, 0).atZone(VN).toInstant();
        Instant end = start.plus(Duration.ofHours(1));

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    appointmentService.create(
                        new CreateAppointmentRequest(testDoctorId, "Khám test đa luồng", start, end),
                        testPatientId
                    );
                    successCount.incrementAndGet();
                } catch (ConflictException ex) {
                    conflictCount.incrementAndGet();
                } catch (Throwable ex) {
                    unexpectedErrors.add(ex);
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown(); // Cả 10 luồng bắn vào cùng một thời điểm
        boolean finished = doneLatch.await(15, TimeUnit.SECONDS);
        executor.shutdownNow();

        assertTrue(finished, "Các luồng test bị quá thời gian chờ");
        assertTrue(unexpectedErrors.isEmpty(), "Có lỗi ngoài dự kiến: " + unexpectedErrors);
        assertEquals(1, successCount.get(), "Phải có đúng 1 lượt đặt thành công");
        assertEquals(threadCount - 1, conflictCount.get(), "9 lượt còn lại phải báo trùng giờ");
        assertEquals(1, appointmentRepository.findActiveInRange(
            testDoctorId, start, end, List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED)).size());
    }
}
