package com.clinic.clinic_appointment_api.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.clinic.clinic_appointment_api.dto.AppointmentResponse;
import com.clinic.clinic_appointment_api.dto.CreateAppointmentRequest;
import com.clinic.clinic_appointment_api.dto.RescheduleAppointmentRequest;
import com.clinic.clinic_appointment_api.service.AppointmentService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateAppointmentRequest request) {
        Long patientId = Long.valueOf(jwt.getSubject());
        return appointmentService.create(request, patientId);
    }

    @GetMapping("/my")
    public List<AppointmentResponse> getMyAppointments(@AuthenticationPrincipal Jwt jwt) {
        Long patientId = Long.valueOf(jwt.getSubject());
        return appointmentService.getMyAppointments(patientId);
    }

    @GetMapping
    public List<AppointmentResponse> getAllAppointments() {
        return appointmentService.getAllAppointments();
    }

    @PatchMapping("/{id}/confirm")
    public AppointmentResponse confirm(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return appointmentService.confirm(
            id,
            currentUserId(jwt),
            isAdmin(jwt)
        );
    }

    @PutMapping("/{id}")
    public AppointmentResponse reschedule(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RescheduleAppointmentRequest request) {
        return appointmentService.reschedule(
            id,
            currentUserId(jwt),
            isAdmin(jwt),
            request
        );
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentResponse cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return appointmentService.cancel(
            id,
            currentUserId(jwt),
            isAdmin(jwt)
        );
    }

    private Long currentUserId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }

    private boolean isAdmin(Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("role"));
    }
}
