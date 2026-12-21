package com.clinic.clinic_appointment_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import com.clinic.clinic_appointment_api.dto.AppointmentResponse;
import com.clinic.clinic_appointment_api.dto.CreateAppointmentRequest;
import com.clinic.clinic_appointment_api.dto.RescheduleAppointmentRequest;
import com.clinic.clinic_appointment_api.dto.TimeSlotResponse;
import com.clinic.clinic_appointment_api.entity.Appointment;
import com.clinic.clinic_appointment_api.entity.AppointmentStatus;
import com.clinic.clinic_appointment_api.entity.Doctor;
import com.clinic.clinic_appointment_api.entity.User;

import com.clinic.clinic_appointment_api.exception.BadRequestException;
import com.clinic.clinic_appointment_api.exception.ConflictException;
import com.clinic.clinic_appointment_api.exception.ForbiddenException;
import com.clinic.clinic_appointment_api.exception.NotFoundException;

import com.clinic.clinic_appointment_api.repository.AppointmentRepository;
import com.clinic.clinic_appointment_api.repository.DoctorRepository;
import com.clinic.clinic_appointment_api.repository.UserRepository;


@Service
public class AppointmentService {

    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalTime OPEN_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSE_TIME = LocalTime.of(17, 0);
    private static final Duration MIN_DURATION = Duration.ofMinutes(30);
    private static final Duration MAX_DURATION = Duration.ofHours(2);
    private static final Duration HOLD_DURATION = Duration.ofMinutes(15);

    private static final List<AppointmentStatus> ACTIVE_STATUSES =
        List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AppointmentResponse create(CreateAppointmentRequest req, Long patientId) {
        // 1. Chặn các yêu cầu vô lý ngay từ cửa
        validateTimeRange(req.startTime(), req.endTime());

        Doctor doctor = doctorRepository.findByIdForUpdate(req.doctorId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy bác sĩ với id: " + req.doctorId()));
        if (!doctor.isActive()) {
            throw new ConflictException("Bác sĩ hiện đang tạm nghỉ, không nhận lịch mới");
        }

        User patient = userRepository.findById(patientId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy bệnh nhân với id: " + patientId));

        // 2. Kiểm tra trùng giờ
        boolean overlapped = appointmentRepository.existsOverlapping(
            doctor.getId(), req.startTime(), req.endTime(), ACTIVE_STATUSES);
        if (overlapped) {
            throw new ConflictException("Bác sĩ đã có lịch khám trong khung giờ này");
        }

        // 3. Lưu ở trạng thái chờ xác nhận, giữ chỗ tạm 15 phút
        Appointment appointment = new Appointment();
        appointment.setDoctor(doctor);
        appointment.setPatient(patient);
        appointment.setReason(req.reason().trim());
        appointment.setStartTime(req.startTime());
        appointment.setEndTime(req.endTime());
        appointment.setStatus(AppointmentStatus.PENDING);
        appointment.setExpiresAt(Instant.now().plus(HOLD_DURATION));

        return AppointmentResponse.from(appointmentRepository.save(appointment));
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getMyAppointments(Long patientId) {
        if (!userRepository.existsById(patientId)) {
            throw new NotFoundException("Không tìm thấy bệnh nhân với id: " + patientId);
        }
        return appointmentRepository.findByPatientIdOrderByStartTimeDesc(patientId)
            .stream()
            .map(AppointmentResponse::from)
            .toList();
    }

    @Transactional
    public AppointmentResponse reschedule(
            Long appointmentId, Long currentUserId, boolean isAdmin, RescheduleAppointmentRequest req) {
        validateTimeRange(req.startTime(), req.endTime());

        Appointment appointment = findAppointmentOrThrow(appointmentId);
        checkOwnerOrAdmin(appointment, currentUserId, isAdmin);

        // Khóa bác sĩ trước khi kiểm tra trùng giờ để đổi lịch không đụng với đặt mới cùng lúc
        Doctor doctor = doctorRepository.findByIdForUpdate(appointment.getDoctor().getId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy bác sĩ"));
        if (!doctor.isActive()) {
            throw new ConflictException("Bác sĩ hiện đang tạm nghỉ, không thể đổi lịch");
        }
        if (!ACTIVE_STATUSES.contains(appointment.getStatus())) {
            throw new ConflictException("Chỉ đổi giờ được với lịch đang chờ xác nhận hoặc đã xác nhận");
        }
        if (!appointment.getStartTime().isAfter(Instant.now())) {
            throw new ConflictException("Không thể đổi lịch khám đã bắt đầu hoặc đã qua");
        }

        boolean overlapped = appointmentRepository.existsOverlappingExcludingId(
            doctor.getId(), appointment.getId(), req.startTime(), req.endTime(), ACTIVE_STATUSES);
        if (overlapped) {
            throw new ConflictException("Khung giờ mới bị trùng với một lịch khám khác của bác sĩ");
        }

        appointment.setStartTime(req.startTime());
        appointment.setEndTime(req.endTime());
        if (req.reason() != null && !req.reason().isBlank()) {
            appointment.setReason(req.reason().trim());
        }
        return AppointmentResponse.from(appointmentRepository.save(appointment));
    }

    @Transactional
    public AppointmentResponse cancel(Long appointmentId, Long currentUserId, boolean isAdmin) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        checkOwnerOrAdmin(appointment, currentUserId, isAdmin);

        if (!ACTIVE_STATUSES.contains(appointment.getStatus())) {
            throw new ConflictException("Lịch khám này đã hủy hoặc đã quá hạn trước đó");
        }
        if (!appointment.getStartTime().isAfter(Instant.now())) {
            throw new ConflictException("Không thể hủy lịch khám đã bắt đầu hoặc đã kết thúc");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setExpiresAt(null);
        return AppointmentResponse.from(appointmentRepository.save(appointment));
    }

    @Transactional
    public AppointmentResponse confirm(Long appointmentId, Long currentUserId, boolean isAdmin) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        checkOwnerOrAdmin(appointment, currentUserId, isAdmin);

        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new ConflictException("Chỉ có thể xác nhận lịch đang ở trạng thái chờ xác nhận");
        }
        // Chặn xác nhận ngay cả khi đơn vừa quá 15 phút mà tác vụ quét 60 giây chưa kịp chạy tới
        if (appointment.getExpiresAt() != null && !appointment.getExpiresAt().isAfter(Instant.now())) {
            throw new ConflictException("Lịch khám đã quá hạn giữ chỗ 15 phút, vui lòng đặt lại");
        }

        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setExpiresAt(null);
        return AppointmentResponse.from(appointmentRepository.save(appointment));
    }

    @Transactional(readOnly = true)
    public List<TimeSlotResponse> getAvailableSlots(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy bác sĩ với id: " + doctorId));

        if (!doctor.isActive()) {
            return List.of(); // Bác sĩ đang nghỉ nên không còn giờ trống
        }

        Instant dayStart = date.atTime(OPEN_TIME).atZone(CLINIC_ZONE).toInstant();
        Instant dayEnd = date.atTime(CLOSE_TIME).atZone(CLINIC_ZONE).toInstant();

        List<Appointment> booked = appointmentRepository.findActiveInRange(
            doctorId, dayStart, dayEnd, ACTIVE_STATUSES);

        List<TimeSlotResponse> freeSlots = new ArrayList<>();
        Instant cursor = dayStart;

        for (Appointment appt : booked) {
            Instant busyStart = appt.getStartTime().isBefore(dayStart) ? dayStart : appt.getStartTime();
            Instant busyEnd = appt.getEndTime().isAfter(dayEnd) ? dayEnd : appt.getEndTime();

            if (busyStart.isAfter(cursor)) {
                freeSlots.add(new TimeSlotResponse(cursor, busyStart));
            }
            if (busyEnd.isAfter(cursor)) {
                cursor = busyEnd;
            }
        }

        if (dayEnd.isAfter(cursor)) {
            freeSlots.add(new TimeSlotResponse(cursor, dayEnd));
        }

        return freeSlots;
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAllAppointments() {
        return appointmentRepository.findAllByOrderByStartTimeDesc()
            .stream()
            .map(AppointmentResponse::from)
            .toList();
    }

    private void validateTimeRange(Instant startTime, Instant endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new BadRequestException("Giờ kết thúc phải sau giờ bắt đầu");
        }
        if (!startTime.isAfter(Instant.now())) {
            throw new BadRequestException("Không thể đặt lịch trong quá khứ");
        }

        Duration duration = Duration.between(startTime, endTime);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new BadRequestException("Thời lượng mỗi lượt khám phải từ 30 phút đến 2 tiếng");
        }

        ZonedDateTime localStart = startTime.atZone(CLINIC_ZONE);
        ZonedDateTime localEnd = endTime.atZone(CLINIC_ZONE);

        if (!localStart.toLocalDate().equals(localEnd.toLocalDate())) {
            throw new BadRequestException("Lịch khám phải bắt đầu và kết thúc trong cùng một ngày");
        }
        if (localStart.toLocalTime().isBefore(OPEN_TIME) || localEnd.toLocalTime().isAfter(CLOSE_TIME)) {
            throw new BadRequestException("Phòng khám chỉ nhận lịch từ 08:00 đến 17:00 (giờ Việt Nam)");
        }
    }

    private Appointment findAppointmentOrThrow(Long id) {
        return appointmentRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy lịch khám với id: " + id));
    }

    private void checkOwnerOrAdmin(Appointment appointment, Long currentUserId, boolean isAdmin) {
        if (!isAdmin && !appointment.getPatient().getId().equals(currentUserId)) {
            throw new ForbiddenException("Bạn không có quyền thao tác trên lịch khám của người khác");
        }
    }


}
