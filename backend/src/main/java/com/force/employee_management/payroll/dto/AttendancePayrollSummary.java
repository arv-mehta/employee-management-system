package com.force.employee_management.payroll.dto;

import java.math.BigDecimal;

public record AttendancePayrollSummary(
        BigDecimal presentDays,
        BigDecimal halfDays,
        BigDecimal absentDays,
        BigDecimal attendanceLeaveDays,
        BigDecimal holidayDays,
        BigDecimal approvedLeaveDays
) {
}
