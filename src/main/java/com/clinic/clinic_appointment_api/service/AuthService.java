package com.clinic.clinic_appointment_api.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinic.clinic_appointment_api.dto.AuthResponse;
import com.clinic.clinic_appointment_api.dto.LoginRequest;
import com.clinic.clinic_appointment_api.dto.RegisterRequest;

import com.clinic.clinic_appointment_api.entity.Role;
import com.clinic.clinic_appointment_api.entity.User;

import com.clinic.clinic_appointment_api.exception.ConflictException;
import com.clinic.clinic_appointment_api.exception.UnauthorizedException;

import com.clinic.clinic_appointment_api.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email này đã được đăng ký");
        }
        // Người tự đăng ký luôn nhận quyền PATIENT, không được tự chọn ADMIN
        String encoded = passwordEncoder.encode(req.password());
        User saved = userRepository.save(new User(req.fullName().trim(), email, encoded, Role.PATIENT));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new UnauthorizedException("Email hoặc mật khẩu không đúng"));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Email hoặc mật khẩu không đúng");
        }
        return toResponse(user);
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(
            jwtService.generateToken(user),
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole()
        );
    }
}
