package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.PayrollRuleBasis;

import java.math.BigDecimal;

public record PayrollDeductionRuleResponse(
        boolean enabled,
        PayrollRuleBasis basis,
        BigDecimal ratePercent,
        BigDecimal thresholdAmount,
        BigDecimal fixedAmount,
        BigDecimal capAmount
) {
}
