package com.force.employee_management.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EmployeeBankDetailsRequest {

    @NotBlank
    @Size(max = 120)
    private String accountHolderName;

    @NotBlank
    @Pattern(regexp = "^\\d{6,18}$", message = "Account number must contain 6 to 18 digits")
    private String accountNumber;

    @NotBlank
    @Pattern(regexp = "(?i)^[A-Z]{4}0[A-Z0-9]{6}$", message = "Enter a valid 11-character IFSC code")
    private String ifscCode;

    @Size(max = 120)
    private String bankName;

    @Size(max = 120)
    private String branchName;

    @Pattern(regexp = "(?i)^$|^[A-Z]{5}\\d{4}[A-Z]$", message = "Enter a valid PAN")
    private String panNumber;

    @Pattern(regexp = "(?i)^$|^(\\d{12}|[A-Z0-9/-]{1,30})$", message = "Enter a valid UAN or PF member number")
    private String pfUan;

    @Pattern(regexp = "^$|^\\d{17}$", message = "ESIC number must contain 17 digits")
    private String esicNumber;

    public String getAccountHolderName() {
        return accountHolderName;
    }

    public void setAccountHolderName(String accountHolderName) {
        this.accountHolderName = accountHolderName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getIfscCode() {
        return ifscCode;
    }

    public void setIfscCode(String ifscCode) {
        this.ifscCode = ifscCode;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getPanNumber() {
        return panNumber;
    }

    public void setPanNumber(String panNumber) {
        this.panNumber = panNumber;
    }

    public String getPfUan() {
        return pfUan;
    }

    public void setPfUan(String pfUan) {
        this.pfUan = pfUan;
    }

    public String getEsicNumber() {
        return esicNumber;
    }

    public void setEsicNumber(String esicNumber) {
        this.esicNumber = esicNumber;
    }
}
