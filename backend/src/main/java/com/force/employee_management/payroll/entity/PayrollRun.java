package com.force.employee_management.payroll.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "payroll_runs",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_payroll_run_year_month",
                columnNames = {"pay_year", "pay_month"}
        ),
        indexes = @Index(name = "idx_payroll_run_period", columnList = "period_start,period_end")
)
public class PayrollRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pay_year", nullable = false)
    private int year;

    @Column(name = "pay_month", nullable = false)
    private int month;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "payout_date", nullable = false)
    private LocalDate payoutDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PayrollRunStatus status = PayrollRunStatus.DRAFT;

    @Column(name = "policy_id")
    private Long policyId;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "finalized_by")
    private String finalizedBy;

    @Column(name = "finalized_at")
    private LocalDateTime finalizedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Version
    private long version;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public int getYear() { return year; }
    public void setYear(int value) { year = value; }
    public int getMonth() { return month; }
    public void setMonth(int value) { month = value; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate value) { periodStart = value; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate value) { periodEnd = value; }
    public LocalDate getPayoutDate() { return payoutDate; }
    public void setPayoutDate(LocalDate value) { payoutDate = value; }
    public PayrollRunStatus getStatus() { return status; }
    public void setStatus(PayrollRunStatus value) { status = value; }
    public Long getPolicyId() { return policyId; }
    public void setPolicyId(Long value) { policyId = value; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String value) { createdBy = value; }
    public String getFinalizedBy() { return finalizedBy; }
    public void setFinalizedBy(String value) { finalizedBy = value; }
    public LocalDateTime getFinalizedAt() { return finalizedAt; }
    public void setFinalizedAt(LocalDateTime value) { finalizedAt = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
