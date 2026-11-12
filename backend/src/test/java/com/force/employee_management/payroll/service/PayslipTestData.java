package com.force.employee_management.payroll.service;

import com.force.employee_management.payroll.dto.*;
import com.force.employee_management.payroll.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Arrays;

public final class PayslipTestData {
    private PayslipTestData() {
    }

    public static PayslipResponse slip() {
        return slip("Demo Employer", List.of(new PayslipComponentSnapshot(
                PayrollComponentCode.BASIC, "Basic pay", SalaryComponentCategory.FIXED_EARNING,
                new BigDecimal("30000.00"), ComponentTaxTreatment.TAXABLE, true)), LocalDateTime.of(2026, 11, 30, 12, 0));
    }

    public static PayslipResponse slip(String company, List<PayslipComponentSnapshot> earnings, LocalDateTime finalizedAt) {
        BigDecimal zero = BigDecimal.ZERO;
        return new PayslipResponse(44L, "BT-202611-EMP001", "INR",
                new PayslipEmployerSnapshot(company, null, "Demo Road", "City", "State", "123456",
                        "payroll@example.test", null, null, null, null, null, null),
                new PayslipEmployeeSnapshot(7L, "EMP001", "Demo Employee", "Supervisor", "Construction",
                        LocalDate.of(2020, 1, 1), "Site", "MONTHLY", "Demo Bank", "******1234",
                        "******5678", "******1234", "******4321", "******9876"),
                new PayslipPayPeriodSnapshot(11, 2026, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                        LocalDate.of(2026, 11, 30), new BigDecimal("30.00"), new BigDecimal("30.00"), zero,
                        new AttendancePayrollSummary(new BigDecimal("30"), zero, zero, zero, zero, zero)),
                earnings,
                List.of(new PayslipComponentSnapshot(PayrollComponentCode.EMPLOYEE_PF, "Employee PF",
                        SalaryComponentCategory.EMPLOYEE_DEDUCTION, new BigDecimal("3000.00"),
                        ComponentTaxTreatment.TAXABLE, false)),
                List.of(new PayslipComponentSnapshot(PayrollComponentCode.EMPLOYER_PF, "Employer PF",
                        SalaryComponentCategory.EMPLOYER_CONTRIBUTION, new BigDecimal("3000.00"),
                        ComponentTaxTreatment.TAXABLE, false)),
                new BigDecimal("30000.00"), new BigDecimal("3000.00"), new BigDecimal("27000.00"),
                new BigDecimal("3000.00"), "Rupees Twenty seven thousand Only", 5L, 3L, finalizedAt);
    }

    public static PayslipResponse fullSlip() {
        var source = slip();
        var components = Arrays.stream(SalaryComponentCode.values()).map(code -> new PayslipComponentSnapshot(
                PayrollComponentCode.valueOf(code.name()), code.getLabel(), code.getCategory(),
                switch (code) {
                    case BASIC -> new BigDecimal("30000.00");
                    case EMPLOYEE_PF, EMPLOYER_PF -> new BigDecimal("3000.00");
                    default -> BigDecimal.ZERO;
                }, ComponentTaxTreatment.TAXABLE, false)).toList();
        return new PayslipResponse(source.id(), source.payslipId(), source.currency(), source.employer(),
                source.employee(), source.payPeriod(),
                components.stream().filter(c -> c.category() == SalaryComponentCategory.FIXED_EARNING
                        || c.category() == SalaryComponentCategory.VARIABLE_EARNING).toList(),
                components.stream().filter(c -> c.category() == SalaryComponentCategory.EMPLOYEE_DEDUCTION).toList(),
                components.stream().filter(c -> c.category() == SalaryComponentCategory.EMPLOYER_CONTRIBUTION).toList(),
                source.grossEarnings(), source.totalDeductions(), source.netPayableAmount(),
                source.employerContributionsTotal(), source.netPayableInWords(), source.salaryStructureId(),
                source.payrollPolicyId(), source.finalizedAt());
    }
}
