package com.force.employee_management.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PayslipResponse(
        Long id,
        String payslipId,
        String currency,
        PayslipEmployerSnapshot employer,
        PayslipEmployeeSnapshot employee,
        PayslipPayPeriodSnapshot payPeriod,
        List<PayslipComponentSnapshot> earnings,
        List<PayslipComponentSnapshot> deductions,
        List<PayslipComponentSnapshot> employerContributions,
        BigDecimal grossEarnings,
        BigDecimal totalDeductions,
        BigDecimal netPayableAmount,
        BigDecimal employerContributionsTotal,
        String netPayableInWords,
        Long salaryStructureId,
        Long payrollPolicyId,
        LocalDateTime finalizedAt
) {
}
