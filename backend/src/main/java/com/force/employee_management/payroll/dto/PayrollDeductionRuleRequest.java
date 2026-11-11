package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.PayrollRuleBasis;

import java.math.BigDecimal;

public class PayrollDeductionRuleRequest {

    private boolean enabled;
    private PayrollRuleBasis basis;
    private BigDecimal ratePercent = BigDecimal.ZERO;
    private BigDecimal thresholdAmount = BigDecimal.ZERO;
    private BigDecimal fixedAmount = BigDecimal.ZERO;
    private BigDecimal capAmount = BigDecimal.ZERO;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean value) { enabled = value; }
    public PayrollRuleBasis getBasis() { return basis; }
    public void setBasis(PayrollRuleBasis value) { basis = value; }
    public BigDecimal getRatePercent() { return ratePercent; }
    public void setRatePercent(BigDecimal value) { ratePercent = value; }
    public BigDecimal getThresholdAmount() { return thresholdAmount; }
    public void setThresholdAmount(BigDecimal value) { thresholdAmount = value; }
    public BigDecimal getFixedAmount() { return fixedAmount; }
    public void setFixedAmount(BigDecimal value) { fixedAmount = value; }
    public BigDecimal getCapAmount() { return capAmount; }
    public void setCapAmount(BigDecimal value) { capAmount = value; }
}
