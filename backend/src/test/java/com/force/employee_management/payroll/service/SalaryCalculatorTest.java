package com.force.employee_management.payroll.service;

import com.force.employee_management.payroll.entity.SalaryComponentCode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SalaryCalculatorTest {

    @Test
    void totalsEarningsAndEmployeeDeductionsWithoutEmployerContributions() {
        Map<SalaryComponentCode, BigDecimal> components = new EnumMap<>(SalaryComponentCode.class);
        components.put(SalaryComponentCode.BASIC, new BigDecimal("20000.00"));
        components.put(SalaryComponentCode.OVERTIME_PAY, new BigDecimal("1250.00"));
        components.put(SalaryComponentCode.EMPLOYEE_PF, new BigDecimal("2400.00"));
        components.put(SalaryComponentCode.EMPLOYER_PF, new BigDecimal("2400.00"));

        SalaryCalculator.Totals totals = SalaryCalculator.calculate(components);

        assertEquals(new BigDecimal("21250.00"), totals.grossEarnings());
        assertEquals(new BigDecimal("2400.00"), totals.employeeDeductions());
        assertEquals(new BigDecimal("18850.00"), totals.estimatedNetPay());
        assertEquals(new BigDecimal("2400.00"), totals.employerContributions());
    }

    @Test
    void returnsZeroTotalsForUnconfiguredComponents() {
        SalaryCalculator.Totals totals = SalaryCalculator.calculate(Map.of());

        assertEquals(new BigDecimal("0.00"), totals.grossEarnings());
        assertEquals(new BigDecimal("0.00"), totals.employeeDeductions());
        assertEquals(new BigDecimal("0.00"), totals.estimatedNetPay());
        assertEquals(new BigDecimal("0.00"), totals.employerContributions());
    }
}
