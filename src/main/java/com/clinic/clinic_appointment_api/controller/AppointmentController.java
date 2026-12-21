package com.clinic.clinic_appointment_api.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.clinic.clinic_appointment_api.dto.AppointmentResponse;
import com.clinic.clinic_appointment_api.dto.CreateAppointmentRequest;
import com.clinic.clinic_appointment_api.dto.RescheduleAppointmentRequest;
import com.clinic.clinic_appointment_api.service.AppointmentService;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse create(@Valid @RequestBody CreateAppointmentRequest request) {
        return appointmentService.create(request);
    }

    @GetMapping("/my")
    public List<AppointmentResponse> getMyAppointments(@RequestParam Long patientId) {
        return appointmentService.getMyAppointments(patientId);
    }

    @PutMapping("/{id}")
    public AppointmentResponse reschedule(
            @PathVariable Long id,
            @Valid @RequestBody RescheduleAppointmentRequest request) {
        return appointmentService.reschedule(id, request);
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentResponse cancel(
            @PathVariable Long id,
            @RequestParam Long patientId) {
        return appointmentService.cancel(id, patientId);
    }
}
