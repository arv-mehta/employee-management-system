package com.force.employee_management.payroll.service;

import com.force.employee_management.payroll.entity.SalaryComponentCategory;
import com.force.employee_management.payroll.entity.SalaryComponentCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public class SalaryCalculator {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private SalaryCalculator() {
    }

    public static Totals calculate(Map<SalaryComponentCode, BigDecimal> components) {
        BigDecimal earnings = totalFor(components, SalaryComponentCategory.FIXED_EARNING)
                .add(totalFor(components, SalaryComponentCategory.VARIABLE_EARNING));
        BigDecimal deductions = totalFor(components, SalaryComponentCategory.EMPLOYEE_DEDUCTION);
        BigDecimal employerContributions = totalFor(
                components,
                SalaryComponentCategory.EMPLOYER_CONTRIBUTION
        );
        return new Totals(
                money(earnings),
                money(deductions),
                money(earnings.subtract(deductions)),
                money(employerContributions)
        );
    }

    private static BigDecimal totalFor(
            Map<SalaryComponentCode, BigDecimal> components,
            SalaryComponentCategory category
    ) {
        return components.entrySet().stream()
                .filter(entry -> entry.getKey().getCategory() == category)
                .map(Map.Entry::getValue)
                .reduce(ZERO, BigDecimal::add);
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public record Totals(
            BigDecimal grossEarnings,
            BigDecimal employeeDeductions,
            BigDecimal estimatedNetPay,
            BigDecimal employerContributions
    ) {
    }
}
