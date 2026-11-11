package com.force.employee_management.payroll.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "employer_profile")
public class EmployerProfile {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(name = "company_name", nullable = false, length = 160)
    private String companyName;

    @Column(name = "company_logo_url", length = 500)
    private String companyLogoUrl;

    @Column(name = "registered_address", nullable = false, length = 500)
    private String registeredAddress;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String state;

    @Column(name = "pin_code", nullable = false, length = 12)
    private String pinCode;

    @Column(name = "contact_email", length = 254)
    private String contactEmail;

    @Column(name = "contact_phone", length = 32)
    private String contactPhone;

    @Column(length = 20)
    private String tan;

    @Column(length = 20)
    private String pan;

    @Column(length = 24)
    private String gstin;

    @Column(length = 24)
    private String cin;

    @Column(name = "pf_establishment_code", length = 30)
    private String pfEstablishmentCode;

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

    public Long getId() { return id; }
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
