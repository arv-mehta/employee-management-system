package com.force.employee_management.employee.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "employee_bank_details")
public class EmployeeBankDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, unique = true)
    private Employee employee;

    @Column(name = "account_holder_name_encrypted", nullable = false, length = 512)
    private String accountHolderNameEncrypted;

    @Column(name = "account_number_encrypted", nullable = false, length = 512)
    private String accountNumberEncrypted;

    @Column(name = "ifsc_code_encrypted", nullable = false, length = 512)
    private String ifscCodeEncrypted;

    @Column(name = "bank_name_encrypted", length = 512)
    private String bankNameEncrypted;

    @Column(name = "branch_name_encrypted", length = 512)
    private String branchNameEncrypted;

    @Column(name = "pan_number_encrypted", length = 512)
    private String panNumberEncrypted;

    @Column(name = "pf_uan_encrypted", length = 512)
    private String pfUanEncrypted;

    @Column(name = "esic_number_encrypted", length = 512)
    private String esicNumberEncrypted;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public String getAccountHolderNameEncrypted() {
        return accountHolderNameEncrypted;
    }

    public void setAccountHolderNameEncrypted(String accountHolderNameEncrypted) {
        this.accountHolderNameEncrypted = accountHolderNameEncrypted;
    }

    public String getAccountNumberEncrypted() {
        return accountNumberEncrypted;
    }

    public void setAccountNumberEncrypted(String accountNumberEncrypted) {
        this.accountNumberEncrypted = accountNumberEncrypted;
    }

    public String getIfscCodeEncrypted() {
        return ifscCodeEncrypted;
    }

    public void setIfscCodeEncrypted(String ifscCodeEncrypted) {
        this.ifscCodeEncrypted = ifscCodeEncrypted;
    }

    public String getBankNameEncrypted() {
        return bankNameEncrypted;
    }

    public void setBankNameEncrypted(String bankNameEncrypted) {
        this.bankNameEncrypted = bankNameEncrypted;
    }

    public String getBranchNameEncrypted() {
        return branchNameEncrypted;
    }

    public void setBranchNameEncrypted(String branchNameEncrypted) {
        this.branchNameEncrypted = branchNameEncrypted;
    }

    public String getPanNumberEncrypted() {
        return panNumberEncrypted;
    }

    public void setPanNumberEncrypted(String panNumberEncrypted) {
        this.panNumberEncrypted = panNumberEncrypted;
    }

    public String getPfUanEncrypted() {
        return pfUanEncrypted;
    }

    public void setPfUanEncrypted(String pfUanEncrypted) {
        this.pfUanEncrypted = pfUanEncrypted;
    }

    public String getEsicNumberEncrypted() {
        return esicNumberEncrypted;
    }

    public void setEsicNumberEncrypted(String esicNumberEncrypted) {
        this.esicNumberEncrypted = esicNumberEncrypted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
