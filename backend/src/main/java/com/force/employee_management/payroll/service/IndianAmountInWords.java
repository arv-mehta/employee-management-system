package com.force.employee_management.payroll.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class IndianAmountInWords {

    private static final String[] ONES = {
            "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
            "seventeen", "eighteen", "nineteen"
    };
    private static final String[] TENS = {
            "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
    };

    private IndianAmountInWords() {
    }

    public static String format(BigDecimal amount) {
        BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP);
        long rupees = normalized.longValue();
        int paise = normalized.remainder(BigDecimal.ONE).movePointRight(2).abs().intValue();
        String words = numberToWords(rupees);
        if (words.isEmpty()) words = "zero";
        String result = "Rupees " + capitalize(words) + " Only";
        if (paise > 0) {
            result = "Rupees " + capitalize(words) + " and " + capitalize(numberToWords(paise)) + " Paise Only";
        }
        return result;
    }

    private static String numberToWords(long value) {
        if (value == 0) return "";
        if (value < 0) return "minus " + numberToWords(Math.abs(value));
        if (value < 20) return ONES[(int) value];
        if (value < 100) {
            return TENS[(int) value / 10] + (value % 10 == 0 ? "" : " " + ONES[(int) value % 10]);
        }
        if (value < 1000) {
            return ONES[(int) value / 100] + " hundred"
                    + (value % 100 == 0 ? "" : " " + numberToWords(value % 100));
        }
        long[] divisors = {100_000_000_000L, 1_000_000_000L, 10_000_000L, 100_000L, 1_000L};
        String[] scales = {"kharab", "arab", "crore", "lakh", "thousand"};
        for (int index = 0; index < divisors.length; index++) {
            if (value >= divisors[index]) {
                long quotient = value / divisors[index];
                long remainder = value % divisors[index];
                return numberToWords(quotient) + " " + scales[index]
                        + (remainder == 0 ? "" : " " + numberToWords(remainder));
            }
        }
        return numberToWords(value / 100) + " hundred"
                + (value % 100 == 0 ? "" : " " + numberToWords(value % 100));
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
