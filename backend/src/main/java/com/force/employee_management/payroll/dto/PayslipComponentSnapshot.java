package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.ComponentTaxTreatment;
import com.force.employee_management.payroll.entity.PayrollComponentCode;
import com.force.employee_management.payroll.entity.SalaryComponentCategory;

import java.math.BigDecimal;

public record PayslipComponentSnapshot(
        PayrollComponentCode code,
        String label,
        SalaryComponentCategory category,
        BigDecimal amount,
        ComponentTaxTreatment taxTreatment,
        boolean proratable
) {
}
