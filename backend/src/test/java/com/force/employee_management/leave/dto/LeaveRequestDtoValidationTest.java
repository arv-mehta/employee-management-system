package com.force.employee_management.leave.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeaveRequestDtoValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void employeeSelfServiceRequestDoesNotRequireEmployeeId() {
        LeaveRequestDto request = validRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void adminRequestRequiresEmployeeId() {
        LeaveRequestDto request = validRequest();

        assertFalse(validator.validate(request, LeaveRequestDto.AdminRequest.class).isEmpty());
    }

    private LeaveRequestDto validRequest() {
        LeaveRequestDto request = new LeaveRequestDto();
        request.setLeaveType("CASUAL");
        request.setStartDate(LocalDate.of(2026, 11, 12));
        request.setEndDate(LocalDate.of(2026, 11, 13));
        return request;
    }
}
