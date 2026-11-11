package com.force.employee_management.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PayslipPayPeriodSnapshot(
        int month,
        int year,
        LocalDate periodStart,
        LocalDate periodEnd,
        LocalDate payoutDate,
        BigDecimal totalDays,
        BigDecimal paidDays,
        BigDecimal lossOfPayDays,
        AttendancePayrollSummary attendance
) {
}
