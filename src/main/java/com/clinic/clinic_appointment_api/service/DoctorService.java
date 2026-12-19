package com.clinic.clinic_appointment_api.service;

import com.clinic.clinic_appointment_api.dto.CreateDoctorRequest;
import com.clinic.clinic_appointment_api.dto.DoctorResponse;
import com.clinic.clinic_appointment_api.dto.UpdateDoctorRequest;
import com.clinic.clinic_appointment_api.entity.Doctor;
import com.clinic.clinic_appointment_api.repository.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Transactional
    public DoctorResponse create(CreateDoctorRequest req) {
        String room = req.roomNumber() != null ? req.roomNumber().trim() : null;
        Doctor doctor = new Doctor(req.fullName().trim(), req.specialty().trim(), room, true);
        return DoctorResponse.from(doctorRepository.save(doctor));
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> getAll(String specialty, boolean activeOnly) {
        boolean hasSpecialty = specialty != null && !specialty.isBlank();
        List<Doctor> doctors;

        if (hasSpecialty && activeOnly) {
            doctors = doctorRepository.findBySpecialtyIgnoreCaseAndActiveTrue(specialty.trim());
        } else if (hasSpecialty) {
            doctors = doctorRepository.findBySpecialtyIgnoreCase(specialty.trim());
        } else if (activeOnly) {
            doctors = doctorRepository.findByActiveTrue();
        } else {
            doctors = doctorRepository.findAll();
        }

        return doctors.stream().map(DoctorResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse getById(Long id) {
        return DoctorResponse.from(findDoctorOrThrow(id));
    }

    @Transactional
    public DoctorResponse update(Long id, UpdateDoctorRequest req) {
        Doctor doctor = findDoctorOrThrow(id);

        if (req.fullName() != null && !req.fullName().isBlank()) {
            doctor.setFullName(req.fullName().trim());
        }
        if (req.specialty() != null && !req.specialty().isBlank()) {
            doctor.setSpecialty(req.specialty().trim());
        }
        if (req.roomNumber() != null) {
            doctor.setRoomNumber(req.roomNumber().trim());
        }
        if (req.active() != null) {
            doctor.setActive(req.active()); // Truyền false để tạm khóa bác sĩ
        }

        return DoctorResponse.from(doctorRepository.save(doctor));
    }

    private Doctor findDoctorOrThrow(Long id) {
        return doctorRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bác sĩ với id: " + id));
    }
}
