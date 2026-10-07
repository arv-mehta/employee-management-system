package com.force.employee_management.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CurrentUserResponse {

    private Long userId;
    private String username;
    private String role;

    private Long employeeId;
    private String employeeCode;
    private String fullName;
    private String email;
}