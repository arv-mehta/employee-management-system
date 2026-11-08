package com.force.employee_management.auth.service;

import com.force.employee_management.auth.dto.CurrentUserResponse;
import com.force.employee_management.auth.dto.LoginRequest;
import com.force.employee_management.auth.dto.LoginResponse;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Invalid username or password"));

        if (!user.getEnabled()) {
            throw new RuntimeException("User is disabled");
        }

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new BusinessException("Invalid username or password");
        }

        String token = jwtService.generateToken(
                user.getUsername(),
                user.getRole().name()
        );

        return new LoginResponse(
                token,
                user.getUsername(),
                user.getRole().name()
        );
    }

    public CurrentUserResponse getCurrentUser(String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        CurrentUserResponse.CurrentUserResponseBuilder response =
                CurrentUserResponse.builder()
                        .userId(user.getId())
                        .username(user.getUsername())
                        .role(user.getRole().name());

        if (user.getEmployee() != null) {

            response
                    .employeeId(user.getEmployee().getId())
                    .employeeCode(user.getEmployee().getEmployeeCode())
                    .fullName(user.getEmployee().getFullName())
                    .email(user.getEmployee().getEmail());
        }

        return response.build();
    }
}