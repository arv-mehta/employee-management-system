package com.force.employee_management.auth.config;

import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo.seed-users:true}")
    private boolean seedDemoUsers;

    @Value("${app.bootstrap.admin.username:}")
    private String bootstrapAdminUsername;

    @Value("${app.bootstrap.admin.password:}")
    private String bootstrapAdminPassword;

    @Override
    public void run(String... args) {

        if (seedDemoUsers) {
            createUser(
                    "admin",
                    "admin123",
                    Role.SUPER_ADMIN
            );

            createUser(
                    "manager",
                    "manager123",
                    Role.ADMIN
            );

            createUser(
                    "employee",
                    "employee123",
                    Role.EMPLOYEE
            );
        }

        boolean hasBootstrapUsername = !bootstrapAdminUsername.isBlank();
        boolean hasBootstrapPassword = !bootstrapAdminPassword.isBlank();
        if (hasBootstrapUsername != hasBootstrapPassword) {
            throw new IllegalStateException(
                    "Both bootstrap admin username and password must be configured"
            );
        }

        if (hasBootstrapUsername) {
            createUser(
                    bootstrapAdminUsername,
                    bootstrapAdminPassword,
                    Role.SUPER_ADMIN
            );
        } else if (!seedDemoUsers && userRepository.count() == 0) {
            throw new IllegalStateException(
                    "Configure bootstrap admin credentials before starting an empty demo database"
            );
        }
    }

    private void createUser(
            String username,
            String password,
            Role role) {

        if (userRepository.findByUsername(username).isEmpty()) {

            LocalDateTime now = LocalDateTime.now();

            User user = User.builder()
                    .username(username)
                    .password(passwordEncoder.encode(password))
                    .role(role)
                    .enabled(true)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            userRepository.save(user);

            System.out.println(
                    "Created user: " + username +
                            " | Role: " + role
            );
        }
    }
}