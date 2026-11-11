package com.force.employee_management.payroll.dto;

import com.force.employee_management.payroll.entity.ComponentTaxTreatment;
import com.force.employee_management.payroll.entity.PayrollPayDateRule;
import com.force.employee_management.payroll.entity.PayrollPayFrequency;
import com.force.employee_management.payroll.entity.PayrollProrationBasis;
import com.force.employee_management.payroll.entity.PayrollRoundingMode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Map;

public class PayrollPolicyRequest {

    @NotNull
    private LocalDate effectiveFrom;

    @NotNull
    private PayrollPayFrequency payFrequency;

    @NotNull
    private PayrollPayDateRule payDateRule;

    @Min(1)
    @Max(31)
    private Integer payDayOfMonth;

    @NotNull
    @Pattern(regexp = "[A-Z]{3}")
    private String currency = "INR";

    @NotNull
    private PayrollProrationBasis prorationBasis;

    @NotNull
    private PayrollRoundingMode roundingMode;

    private boolean lopProrationEnabled;

    private Map<String, ComponentTaxTreatment> componentTreatments;

    private Map<String, Boolean> componentProration;

    private Map<String, PayrollDeductionRuleRequest> deductionRules;

    private boolean payrollOwnerConfirmed;

    @AssertTrue(message = "Payroll owner confirmation is required to activate a policy version")
    public boolean isPayrollOwnerConfirmed() {
        return payrollOwnerConfirmed;
    }

    public void setPayrollOwnerConfirmed(boolean payrollOwnerConfirmed) {
        this.payrollOwnerConfirmed = payrollOwnerConfirmed;
    }

    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate value) { effectiveFrom = value; }
    public PayrollPayFrequency getPayFrequency() { return payFrequency; }
    public void setPayFrequency(PayrollPayFrequency value) { payFrequency = value; }
    public PayrollPayDateRule getPayDateRule() { return payDateRule; }
    public void setPayDateRule(PayrollPayDateRule value) { payDateRule = value; }
    public Integer getPayDayOfMonth() { return payDayOfMonth; }
    public void setPayDayOfMonth(Integer value) { payDayOfMonth = value; }
    public String getCurrency() { return currency; }
    public void setCurrency(String value) { currency = value; }
    public PayrollProrationBasis getProrationBasis() { return prorationBasis; }
    public void setProrationBasis(PayrollProrationBasis value) { prorationBasis = value; }
    public PayrollRoundingMode getRoundingMode() { return roundingMode; }
    public void setRoundingMode(PayrollRoundingMode value) { roundingMode = value; }
    public boolean isLopProrationEnabled() { return lopProrationEnabled; }
    public void setLopProrationEnabled(boolean value) { lopProrationEnabled = value; }
    @Size(max = 23)
    public Map<String, ComponentTaxTreatment> getComponentTreatments() { return componentTreatments; }
    public void setComponentTreatments(Map<String, ComponentTaxTreatment> value) { componentTreatments = value; }
    @Size(max = 23)
    public Map<String, Boolean> getComponentProration() { return componentProration; }
    public void setComponentProration(Map<String, Boolean> value) { componentProration = value; }
    @Size(max = 8)
    public Map<String, PayrollDeductionRuleRequest> getDeductionRules() { return deductionRules; }
    public void setDeductionRules(Map<String, PayrollDeductionRuleRequest> value) { deductionRules = value; }
}
