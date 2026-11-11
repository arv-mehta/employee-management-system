package com.force.employee_management.payroll.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployerProfileRequestValidationTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsOptionalEmptyIdentifiers() {
        EmployerProfileRequest request = validRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsMalformedPinAndTaxIdentifiers() {
        EmployerProfileRequest request = validRequest();
        request.setPinCode("41101");
        request.setTan("BAD-TAN");
        request.setPan("BAD-PAN");

        var violations = validator.validate(request);

        assertTrue(violations.stream().anyMatch(violation -> violation.getPropertyPath().toString().equals("pinCode")));
        assertTrue(violations.stream().anyMatch(violation -> violation.getPropertyPath().toString().equals("tan")));
        assertTrue(violations.stream().anyMatch(violation -> violation.getPropertyPath().toString().equals("pan")));
    }

    private EmployerProfileRequest validRequest() {
        EmployerProfileRequest request = new EmployerProfileRequest();
        request.setCompanyName("Example Employer");
        request.setRegisteredAddress("1 Example Road");
        request.setCity("Pune");
        request.setState("Maharashtra");
        request.setPinCode("411001");
        return request;
    }
}
