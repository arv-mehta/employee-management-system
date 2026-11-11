package com.force.employee_management.payroll.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EmployerProfileRequest {

    @NotBlank
    @Size(max = 160)
    private String companyName;

    @Size(max = 500)
    @Pattern(regexp = "^\\s*$|https?://[^\\s]+", message = "Logo URL must use HTTP or HTTPS")
    private String companyLogoUrl;

    @NotBlank
    @Size(max = 500)
    private String registeredAddress;

    @NotBlank
    @Size(max = 100)
    private String city;

    @NotBlank
    @Size(max = 100)
    private String state;

    @NotBlank
    @Pattern(regexp = "[0-9]{6}", message = "PIN code must contain 6 digits")
    private String pinCode;

    @Email
    @Size(max = 254)
    private String contactEmail;

    @Pattern(regexp = "^\\s*$|[+]?[0-9() -]{7,32}", message = "Contact phone format is invalid")
    @Size(max = 32)
    private String contactPhone;

    @Pattern(regexp = "^\\s*$|[A-Z]{4}[0-9]{5}[A-Z]$", message = "TAN format is invalid")
    private String tan;

    @Pattern(regexp = "^\\s*$|[A-Z]{5}[0-9]{4}[A-Z]$", message = "PAN format is invalid")
    private String pan;

    @Pattern(regexp = "^\\s*$|[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$", message = "GSTIN format is invalid")
    private String gstin;

    @Pattern(regexp = "^\\s*$|[A-Z0-9]{21}$", message = "CIN must contain 21 letters or digits")
    private String cin;

    @Pattern(regexp = "^\\s*$|[A-Z0-9/-]{1,30}$", message = "PF establishment code format is invalid")
    private String pfEstablishmentCode;

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String value) { companyName = value; }
    public String getCompanyLogoUrl() { return companyLogoUrl; }
    public void setCompanyLogoUrl(String value) { companyLogoUrl = value; }
    public String getRegisteredAddress() { return registeredAddress; }
    public void setRegisteredAddress(String value) { registeredAddress = value; }
    public String getCity() { return city; }
    public void setCity(String value) { city = value; }
    public String getState() { return state; }
    public void setState(String value) { state = value; }
    public String getPinCode() { return pinCode; }
    public void setPinCode(String value) { pinCode = value; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String value) { contactEmail = value; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String value) { contactPhone = value; }
    public String getTan() { return tan; }
    public void setTan(String value) { tan = value; }
    public String getPan() { return pan; }
    public void setPan(String value) { pan = value; }
    public String getGstin() { return gstin; }
    public void setGstin(String value) { gstin = value; }
    public String getCin() { return cin; }
    public void setCin(String value) { cin = value; }
    public String getPfEstablishmentCode() { return pfEstablishmentCode; }
    public void setPfEstablishmentCode(String value) { pfEstablishmentCode = value; }
}
