package com.clinic.clinic_appointment_api.config;

import com.clinic.clinic_appointment_api.entity.Doctor;
import com.clinic.clinic_appointment_api.entity.Role;
import com.clinic.clinic_appointment_api.entity.User;
import com.clinic.clinic_appointment_api.repository.DoctorRepository;
import com.clinic.clinic_appointment_api.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DoctorRepository doctorRepository;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder, DoctorRepository doctorRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.doctorRepository = doctorRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.saveAll(List.of(
                // Mật khẩu tạm dạng chữ thường để thử nghiệp vụ; sang bước đăng nhập sẽ đổi sang mã hóa
                new User("Quản trị viên", "admin@clinic.local", passwordEncoder.encode("Admin123!"), Role.ADMIN),
                new User("Nguyễn Minh An", "patient1@clinic.local", passwordEncoder.encode("Patient123!"), Role.PATIENT)
            ));
        }

        if (doctorRepository.count() == 0) {
            doctorRepository.saveAll(List.of(
                new Doctor("BS. Trần Văn Hùng", "Nội tổng quát", "P.101", true),
                new Doctor("BS. Lê Thị Mai", "Nhi khoa", "P.102", true),
                new Doctor("BS. Phạm Quốc Tuấn", "Tai Mũi Họng", "P.201", true),
                new Doctor("BS. Võ Ngọc Lan", "Da liễu", "P.202", false) // Đang tạm nghỉ để dễ test lọc
            ));
        }
    }
}
