package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.PayrollRunStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PayrollRunResponse(
        Long id,
        int year,
        int month,
        LocalDate periodStart,
        LocalDate periodEnd,
        LocalDate payoutDate,
        PayrollRunStatus status,
        Long policyId,
        LocalDateTime finalizedAt,
        List<String> warnings,
        List<PayrollRunLineResponse> employees
) {
}
