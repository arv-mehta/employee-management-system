package com.force.employee_management.auth.config;

import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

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