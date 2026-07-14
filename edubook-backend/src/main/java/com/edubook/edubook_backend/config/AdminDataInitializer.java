package com.edubook.edubook_backend.config;

import com.edubook.edubook_backend.model.User;
import com.edubook.edubook_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates a default admin user on first startup if none exists.
 * Credentials: admin@edubook.com / Admin@123
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminDataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.findByEmail("admin@edubook.com").isEmpty()) {
            User admin = new User();
            admin.setEmail("admin@edubook.com");
            admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
            admin.setName("EduBook Admin");
            admin.setRole("admin");
            admin.setIsActive(true);
            userRepository.save(admin);
            log.info("Default admin user created — email: admin@edubook.com, password: Admin@123");
        }
    }
}
