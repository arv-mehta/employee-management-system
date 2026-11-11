package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.ComponentTaxTreatment;
import com.force.employee_management.payroll.entity.PayrollPayDateRule;
import com.force.employee_management.payroll.entity.PayrollPayFrequency;
import com.force.employee_management.payroll.entity.PayrollProrationBasis;
import com.force.employee_management.payroll.entity.PayrollRoundingMode;

import java.time.LocalDate;
import java.util.Map;

public record PayrollPolicyResponse(
        Long id,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        PayrollPayFrequency payFrequency,
        PayrollPayDateRule payDateRule,
        Integer payDayOfMonth,
        String currency,
        PayrollProrationBasis prorationBasis,
        PayrollRoundingMode roundingMode,
        boolean lopProrationEnabled,
        boolean payrollOwnerConfirmed,
        Map<String, ComponentTaxTreatment> componentTreatments,
        Map<String, Boolean> componentProration,
        Map<String, PayrollDeductionRuleResponse> deductionRules
) {
}
