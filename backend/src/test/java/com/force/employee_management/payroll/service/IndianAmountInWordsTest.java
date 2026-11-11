package com.force.employee_management.payroll.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IndianAmountInWordsTest {

    @Test
    void formatsWholeRupeesAndZero() {
        assertEquals("Rupees Zero Only", IndianAmountInWords.format(new BigDecimal("0")));
        assertEquals("Rupees Forty five thousand Only",
                IndianAmountInWords.format(new BigDecimal("45000.00")));
    }

    @Test
    void formatsPaise() {
        assertEquals("Rupees Forty five thousand and Fifty Paise Only",
                IndianAmountInWords.format(new BigDecimal("45000.50")));
    }

    @Test
    void usesIndianLargeNumberScales() {
        assertEquals("Rupees One arab Only",
                IndianAmountInWords.format(new BigDecimal("1000000000.00")));
        assertEquals("Rupees One kharab Only",
                IndianAmountInWords.format(new BigDecimal("100000000000.00")));
    }
}
