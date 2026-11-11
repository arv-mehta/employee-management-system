package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.PayrollPayDateRule;
import com.force.employee_management.payroll.entity.PayrollPayFrequency;
import com.force.employee_management.payroll.entity.PayrollProrationBasis;
import com.force.employee_management.payroll.entity.PayrollRoundingMode;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PayrollPolicyRequestValidationTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void requiresPayrollOwnerConfirmation() {
        PayrollPolicyRequest request = new PayrollPolicyRequest();
        request.setEffectiveFrom(LocalDate.of(2028, 1, 1));
        request.setPayFrequency(PayrollPayFrequency.MONTHLY);
        request.setPayDateRule(PayrollPayDateRule.LAST_WORKING_DAY);
        request.setCurrency("INR");
        request.setProrationBasis(PayrollProrationBasis.CALENDAR_DAYS);
        request.setRoundingMode(PayrollRoundingMode.HALF_UP);

        assertTrue(validator.validate(request).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString()
                        .equals("payrollOwnerConfirmed")));
    }
}
