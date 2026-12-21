package com.clinic.clinic_appointment_api.controller;

import com.clinic.clinic_appointment_api.dto.CreateDoctorRequest;
import com.clinic.clinic_appointment_api.dto.DoctorResponse;
import com.clinic.clinic_appointment_api.dto.TimeSlotResponse;
import com.clinic.clinic_appointment_api.dto.UpdateDoctorRequest;
import com.clinic.clinic_appointment_api.service.AppointmentService;
import com.clinic.clinic_appointment_api.service.DoctorService;
import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    public DoctorController(DoctorService doctorService, AppointmentService appointmentService) {
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // Trả mã 201 khi tạo mới thành công
    public DoctorResponse create(@Valid @RequestBody CreateDoctorRequest request) {
        return doctorService.create(request);
    }

    @GetMapping
    public List<DoctorResponse> getAll(
            @RequestParam(required = false) String specialty,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return doctorService.getAll(specialty, activeOnly);
    }

    @GetMapping("/{id}")
    public DoctorResponse getById(@PathVariable Long id) {
        return doctorService.getById(id);
    }

    @PatchMapping("/{id}")
    public DoctorResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDoctorRequest request) {
        return doctorService.update(id, request);
    }

    @GetMapping("/{id}/available-slots")
    public List<TimeSlotResponse> getAvailableSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointmentService.getAvailableSlots(id, date);
    }
}
