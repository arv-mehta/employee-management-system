package com.force.employee_management.payroll.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class PayrollRunRequest {

    @Min(2000)
    @Max(2200)
    private int year;

    @Min(1)
    @Max(12)
    private int month;

    @NotNull
    private LocalDate payoutDate;

    public int getYear() { return year; }
    public void setYear(int value) { year = value; }
    public int getMonth() { return month; }
    public void setMonth(int value) { month = value; }
    public LocalDate getPayoutDate() { return payoutDate; }
    public void setPayoutDate(LocalDate value) { payoutDate = value; }
}
