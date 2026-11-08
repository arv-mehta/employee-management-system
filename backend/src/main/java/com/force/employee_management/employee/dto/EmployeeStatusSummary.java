package com.force.employee_management.employee.dto;

public record EmployeeStatusSummary(
        long all,
        long active,
        long inactive,
        long onLeave
) {
}
