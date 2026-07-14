package com.edubook.backend.config;

import com.edubook.backend.entity.User;
import com.edubook.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates a default admin user on first startup if none exists.
 * Credentials: admin@edubook.com / Admin@123
 * Change the password immediately after first login in production.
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
            admin.setFullName("EduBook Admin");
            admin.setRole("admin");
            admin.setSubscriptionTier("free");
            admin.setActive(true);
            userRepository.save(admin);
            log.info("Default admin user created — email: admin@edubook.com, password: Admin@123");
        }
    }
}
