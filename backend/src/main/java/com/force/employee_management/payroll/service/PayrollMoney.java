package com.force.employee_management.payroll.service;

import java.math.BigDecimal;

final class PayrollMoney {
    private static final BigDecimal EXCLUSIVE_MAX = new BigDecimal("1000000000000");

    private PayrollMoney() {
    }

    static boolean isValid(BigDecimal amount) {
        return amount != null && amount.signum() >= 0 && amount.scale() <= 2
                && amount.compareTo(EXCLUSIVE_MAX) < 0;
    }
}
