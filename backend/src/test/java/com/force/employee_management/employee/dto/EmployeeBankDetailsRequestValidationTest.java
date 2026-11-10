package com.force.employee_management.employee.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeBankDetailsRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsRequiredBankFieldsAndOptionalIdentifiersWhenBlank() {
        EmployeeBankDetailsRequest request = validRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void acceptsUanOrPfMemberNumberAndOptionalStatutoryIdentifiers() {
        EmployeeBankDetailsRequest request = validRequest();
        request.setPfUan("MH/ABC/12345");
        request.setPanNumber("ABCDE1234F");
        request.setEsicNumber("12345678901234567");

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsInvalidBankAndStatutoryValues() {
        EmployeeBankDetailsRequest request = validRequest();
        request.setAccountNumber("not-an-account");
        request.setIfscCode("INVALID");
        request.setPanNumber("invalid-pan");
        request.setPfUan("invalid pf id");
        request.setEsicNumber("123");

        assertFalse(validator.validate(request).isEmpty());
    }

    private EmployeeBankDetailsRequest validRequest() {
        EmployeeBankDetailsRequest request = new EmployeeBankDetailsRequest();
        request.setAccountHolderName("Asha Kumar");
        request.setAccountNumber("123456789012");
        request.setIfscCode("SBIN0001234");
        request.setBankName("");
        request.setBranchName("");
        request.setPanNumber("");
        request.setPfUan("");
        request.setEsicNumber("");
        return request;
    }
}
