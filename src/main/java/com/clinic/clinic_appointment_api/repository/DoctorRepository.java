package com.clinic.clinic_appointment_api.repository;

import com.clinic.clinic_appointment_api.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    List<Doctor> findByActiveTrue();
    List<Doctor> findBySpecialtyIgnoreCase(String specialty);
    List<Doctor> findBySpecialtyIgnoreCaseAndActiveTrue(String specialty);
}
