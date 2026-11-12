package com.force.employee_management.payroll.service;

public class PayslipEmailException extends RuntimeException {
    public PayslipEmailException(String message) {
        super(message);
    }
}
