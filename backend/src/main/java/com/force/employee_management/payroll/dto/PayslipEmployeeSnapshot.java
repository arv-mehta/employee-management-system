package com.force.employee_management.payroll.dto;

import java.time.LocalDate;

public record PayslipEmployeeSnapshot(
        Long employeeId,
        String employeeCode,
        String fullName,
        String designation,
        String department,
        LocalDate dateOfJoining,
        String workLocation,
        String salaryType,
        String bankName,
        String maskedAccountNumber,
        String maskedIfscCode,
        String maskedPan,
        String maskedUan,
        String maskedEsic
) {
}
