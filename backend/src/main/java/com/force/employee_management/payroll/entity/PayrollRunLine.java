package com.force.employee_management.payroll.entity;

import com.force.employee_management.employee.entity.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "payroll_run_lines",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_payroll_run_employee",
                columnNames = {"payroll_run_id", "employee_id"}
        ),
        indexes = @Index(name = "idx_payroll_line_employee", columnList = "employee_id")
)
public class PayrollRunLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_run_id", nullable = false)
    private PayrollRun payrollRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "paid_days", nullable = false, precision = 7, scale = 2)
    private BigDecimal paidDays = BigDecimal.ZERO;

    @Column(name = "loss_of_pay_days", nullable = false, precision = 7, scale = 2)
    private BigDecimal lossOfPayDays = BigDecimal.ZERO;

    @Column(name = "reviewed", nullable = false)
    private boolean reviewed;

    @Column(name = "variable_earnings_json", columnDefinition = "TEXT", nullable = false)
    private String variableEarningsJson = "{}";

    @Column(name = "manual_deductions_json", columnDefinition = "TEXT", nullable = false)
    private String manualDeductionsJson = "{}";

    @Column(name = "attendance_summary_json", columnDefinition = "TEXT", nullable = false)
    private String attendanceSummaryJson = "{}";

    @Column(name = "approved_leave_days", nullable = false, precision = 7, scale = 2)
    private BigDecimal approvedLeaveDays = BigDecimal.ZERO;

    @Column(name = "preview_json", columnDefinition = "TEXT")
    private String previewJson;

    @Column(name = "payslip_snapshot_json", columnDefinition = "TEXT")
    private String payslipSnapshotJson;

    @Column(name = "gross_earnings", precision = 14, scale = 2)
    private BigDecimal grossEarnings;

    @Column(name = "total_deductions", precision = 14, scale = 2)
    private BigDecimal totalDeductions;

    @Column(name = "net_payable", precision = 14, scale = 2)
    private BigDecimal netPayable;

    @Column(name = "employer_contributions", precision = 14, scale = 2)
    private BigDecimal employerContributions;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public PayrollRun getPayrollRun() { return payrollRun; }
    public void setPayrollRun(PayrollRun value) { payrollRun = value; }
    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee value) { employee = value; }
    public BigDecimal getPaidDays() { return paidDays; }
    public void setPaidDays(BigDecimal value) { paidDays = value; }
    public BigDecimal getLossOfPayDays() { return lossOfPayDays; }
    public void setLossOfPayDays(BigDecimal value) { lossOfPayDays = value; }
    public boolean isReviewed() { return reviewed; }
    public void setReviewed(boolean value) { reviewed = value; }
    public String getVariableEarningsJson() { return variableEarningsJson; }
    public void setVariableEarningsJson(String value) { variableEarningsJson = value; }
    public String getManualDeductionsJson() { return manualDeductionsJson; }
    public void setManualDeductionsJson(String value) { manualDeductionsJson = value; }
    public String getAttendanceSummaryJson() { return attendanceSummaryJson; }
    public void setAttendanceSummaryJson(String value) { attendanceSummaryJson = value; }
    public BigDecimal getApprovedLeaveDays() { return approvedLeaveDays; }
    public void setApprovedLeaveDays(BigDecimal value) { approvedLeaveDays = value; }
    public String getPreviewJson() { return previewJson; }
    public void setPreviewJson(String value) { previewJson = value; }
    public String getPayslipSnapshotJson() { return payslipSnapshotJson; }
    public void setPayslipSnapshotJson(String value) { payslipSnapshotJson = value; }
    public BigDecimal getGrossEarnings() { return grossEarnings; }
    public void setGrossEarnings(BigDecimal value) { grossEarnings = value; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(BigDecimal value) { totalDeductions = value; }
    public BigDecimal getNetPayable() { return netPayable; }
    public void setNetPayable(BigDecimal value) { netPayable = value; }
    public BigDecimal getEmployerContributions() { return employerContributions; }
    public void setEmployerContributions(BigDecimal value) { employerContributions = value; }
}
