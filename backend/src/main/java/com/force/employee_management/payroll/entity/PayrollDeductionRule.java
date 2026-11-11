package com.force.employee_management.payroll.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.math.BigDecimal;

@Embeddable
public class PayrollDeductionRule {

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "basis", length = 32)
    private PayrollRuleBasis basis;

    @Column(name = "rate_percent", precision = 7, scale = 4)
    private BigDecimal ratePercent = BigDecimal.ZERO;

    @Column(name = "threshold_amount", precision = 14, scale = 2)
    private BigDecimal thresholdAmount = BigDecimal.ZERO;

    @Column(name = "fixed_amount", precision = 14, scale = 2)
    private BigDecimal fixedAmount = BigDecimal.ZERO;

    @Column(name = "cap_amount", precision = 14, scale = 2)
    private BigDecimal capAmount = BigDecimal.ZERO;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public PayrollRuleBasis getBasis() {
        return basis;
    }

    public void setBasis(PayrollRuleBasis basis) {
        this.basis = basis;
    }

    public BigDecimal getRatePercent() {
        return ratePercent;
    }

    public void setRatePercent(BigDecimal ratePercent) {
        this.ratePercent = ratePercent;
    }

    public BigDecimal getThresholdAmount() {
        return thresholdAmount;
    }

    public void setThresholdAmount(BigDecimal thresholdAmount) {
        this.thresholdAmount = thresholdAmount;
    }

    public BigDecimal getFixedAmount() {
        return fixedAmount;
    }

    public void setFixedAmount(BigDecimal fixedAmount) {
        this.fixedAmount = fixedAmount;
    }

    public BigDecimal getCapAmount() {
        return capAmount;
    }

    public void setCapAmount(BigDecimal capAmount) {
        this.capAmount = capAmount;
    }
}
