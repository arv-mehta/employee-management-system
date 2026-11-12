package com.force.employee_management.payroll.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "payslip_email_deliveries")
public class PayslipEmailDelivery {
    @Id
    private Long payslipId;
    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String messageReference;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String requestJson;
    @Column(nullable = false)
    private Instant preparedAt;
    private String providerId;
    private Instant attemptedAt;
    private String senderEmail;

    public Long getPayslipId() { return payslipId; }
    public void setPayslipId(Long value) { payslipId = value; }
    public String getMessageReference() { return messageReference; }
    public void setMessageReference(String value) { messageReference = value; }
    public String getRequestJson() { return requestJson; }
    public void setRequestJson(String value) { requestJson = value; }
    public Instant getPreparedAt() { return preparedAt; }
    public void setPreparedAt(Instant value) { preparedAt = value; }
    public String getProviderId() { return providerId; }
    public void setProviderId(String value) { providerId = value; }
    public Instant getAttemptedAt() { return attemptedAt; }
    public void setAttemptedAt(Instant value) { attemptedAt = value; }
    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String value) { senderEmail = value; }
}
