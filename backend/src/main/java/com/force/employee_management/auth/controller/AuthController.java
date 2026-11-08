package com.force.employee_management.auth.controller;

import com.force.employee_management.auth.dto.CurrentUserResponse;
import com.force.employee_management.auth.dto.LoginRequest;
import com.force.employee_management.auth.dto.LoginResponse;
import com.force.employee_management.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public CurrentUserResponse me(
            Authentication authentication) {

        return authService.getCurrentUser(
                authentication.getName()
        );
    }
}