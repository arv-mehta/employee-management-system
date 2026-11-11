package com.force.employee_management.payroll.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PayrollMoneyTest {
    @Test
    void acceptsOnlyAmountsThatFitDatabaseMoneyColumns() {
        assertTrue(PayrollMoney.isValid(new BigDecimal("999999999999.99")));
        assertTrue(PayrollMoney.isValid(new BigDecimal("1E+11")));
        assertTrue(PayrollMoney.isValid(BigDecimal.ZERO));
        assertFalse(PayrollMoney.isValid(new BigDecimal("1000000000000")));
        assertFalse(PayrollMoney.isValid(new BigDecimal("1E+12")));
        assertFalse(PayrollMoney.isValid(new BigDecimal("0.001")));
        assertFalse(PayrollMoney.isValid(new BigDecimal("-0.01")));
        assertFalse(PayrollMoney.isValid(null));
    }
}
