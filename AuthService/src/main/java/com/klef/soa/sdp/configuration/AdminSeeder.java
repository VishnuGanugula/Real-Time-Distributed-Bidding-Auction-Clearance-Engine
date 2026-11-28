package com.klef.soa.sdp.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.klef.soa.sdp.entity.Auth;
import com.klef.soa.sdp.entity.Role;
import com.klef.soa.sdp.repository.AuthRepository;

import lombok.RequiredArgsConstructor;

/**
 * Seeds the initial ADMIN account from environment variables if not already present.
 */
@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AuthRepository authRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.email:}")
    private String adminEmail;

    @Value("${admin.password:}")
    private String adminPassword;

    @Value("${admin.name:System Admin}")
    private String adminName;

    @Value("${admin.contact:9999999999}")
    private String adminContact;

    @Override
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("Skipping initial admin seed: ADMIN_EMAIL or ADMIN_PASSWORD is not configured.");
            return;
        }

        if (authRepository.findByEmail(adminEmail.trim()).isPresent()) {
            log.info("Admin account already exists for email: {}", adminEmail);
            return;
        }

        Auth admin = Auth.builder()
                .name(adminName)
                .email(adminEmail.trim())
                .password(passwordEncoder.encode(adminPassword))
                .contact(adminContact)
                .role(Role.ADMIN)
                .build();

        authRepository.save(admin);
        log.info("Seeded initial ADMIN account for email: {}", adminEmail);
    }
}
