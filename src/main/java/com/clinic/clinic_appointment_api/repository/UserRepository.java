package com.clinic.clinic_appointment_api.repository;

import com.clinic.clinic_appointment_api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}
