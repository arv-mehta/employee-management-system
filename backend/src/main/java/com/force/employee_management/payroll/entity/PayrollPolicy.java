package com.force.employee_management.payroll.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

@Entity
@Table(
        name = "payroll_policies",
        indexes = @Index(name = "idx_payroll_policy_effective", columnList = "effective_from")
)
public class PayrollPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "pay_frequency", nullable = false, length = 24)
    private PayrollPayFrequency payFrequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "pay_date_rule", nullable = false, length = 32)
    private PayrollPayDateRule payDateRule;

    @Column(name = "pay_day_of_month")
    private Integer payDayOfMonth;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "proration_basis", nullable = false, length = 24)
    private PayrollProrationBasis prorationBasis;

    @Enumerated(EnumType.STRING)
    @Column(name = "rounding_mode", nullable = false, length = 24)
    private PayrollRoundingMode roundingMode;

    @Column(name = "lop_proration_enabled", nullable = false)
    private boolean lopProrationEnabled;

    @Column(name = "payroll_owner_confirmed", nullable = false)
    private boolean payrollOwnerConfirmed;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Version
    private long version;

    @ElementCollection
    @CollectionTable(name = "payroll_policy_component_treatments", joinColumns = @JoinColumn(name = "policy_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "component_code", length = 40)
    @Enumerated(EnumType.STRING)
    @Column(name = "treatment", nullable = false, length = 24)
    private Map<PayrollComponentCode, ComponentTaxTreatment> componentTreatments =
            new EnumMap<>(PayrollComponentCode.class);

    @ElementCollection
    @CollectionTable(name = "payroll_policy_component_proration", joinColumns = @JoinColumn(name = "policy_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "component_code", length = 40)
    @Column(name = "proratable", nullable = false)
    private Map<PayrollComponentCode, Boolean> componentProration =
            new EnumMap<>(PayrollComponentCode.class);

    @ElementCollection
    @CollectionTable(name = "payroll_policy_deduction_rules", joinColumns = @JoinColumn(name = "policy_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "deduction_code", length = 40)
    private Map<PayrollDeductionCode, PayrollDeductionRule> deductionRules =
            new EnumMap<>(PayrollDeductionCode.class);

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate value) { effectiveFrom = value; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate value) { effectiveTo = value; }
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
    public boolean isPayrollOwnerConfirmed() { return payrollOwnerConfirmed; }
    public void setPayrollOwnerConfirmed(boolean value) { payrollOwnerConfirmed = value; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String value) { createdBy = value; }
    public Map<PayrollComponentCode, ComponentTaxTreatment> getComponentTreatments() {
        return componentTreatments;
    }
    public void setComponentTreatments(Map<PayrollComponentCode, ComponentTaxTreatment> value) {
        componentTreatments = new EnumMap<>(value);
    }
    public Map<PayrollComponentCode, Boolean> getComponentProration() { return componentProration; }
    public void setComponentProration(Map<PayrollComponentCode, Boolean> value) {
        componentProration = new EnumMap<>(value);
    }
    public Map<PayrollDeductionCode, PayrollDeductionRule> getDeductionRules() { return deductionRules; }
    public void setDeductionRules(Map<PayrollDeductionCode, PayrollDeductionRule> value) {
        deductionRules = new EnumMap<>(value);
    }
}
