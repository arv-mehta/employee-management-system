package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.SalaryComponentCategory;
import com.force.employee_management.payroll.entity.SalaryComponentCode;

import java.math.BigDecimal;

public record SalaryComponentResponse(
        SalaryComponentCode code,
        String label,
        SalaryComponentCategory category,
        BigDecimal amount
) {
}
