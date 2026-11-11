package com.force.employee_management.payroll.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

public class PayrollRunLineUpdateRequest {

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("366.00")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal paidDays;

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("366.00")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal lossOfPayDays;

    private Map<String, BigDecimal> variableEarnings;
    private Map<String, BigDecimal> manualDeductions;
    private boolean reviewed;

    public BigDecimal getPaidDays() { return paidDays; }
    public void setPaidDays(BigDecimal value) { paidDays = value; }
    public BigDecimal getLossOfPayDays() { return lossOfPayDays; }
    public void setLossOfPayDays(BigDecimal value) { lossOfPayDays = value; }
    public Map<String, BigDecimal> getVariableEarnings() { return variableEarnings; }
    public void setVariableEarnings(Map<String, BigDecimal> value) { variableEarnings = value; }
    public Map<String, BigDecimal> getManualDeductions() { return manualDeductions; }
    public void setManualDeductions(Map<String, BigDecimal> value) { manualDeductions = value; }
    public boolean isReviewed() { return reviewed; }
    public void setReviewed(boolean value) { reviewed = value; }
}
