package com.force.employee_management.payroll.service;

import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.payroll.dto.PayslipEmailResponse;
import com.force.employee_management.payroll.dto.PayslipResponse;
import com.force.employee_management.payroll.entity.PayslipEmailDelivery;
import com.force.employee_management.payroll.repository.PayrollRunLineRepository;
import com.force.employee_management.payroll.repository.PayslipEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.Objects;
import org.springframework.transaction.TransactionDefinition;

@Service
public class PayslipEmailService {
    private static final Logger log = LoggerFactory.getLogger(PayslipEmailService.class);
    private final PayrollRunService payroll;
    private final PayrollRunLineRepository lines;
    private final PayslipEmailDeliveryRepository deliveries;
    private final PayslipPdfService pdf;
    private final GmailEmailClient client;
    private final TransactionTemplate transaction;
    private final AuditLogService audit;

    public PayslipEmailService(PayrollRunService payroll, PayrollRunLineRepository lines,
                               PayslipEmailDeliveryRepository deliveries, PayslipPdfService pdf,
                               GmailEmailClient client, PlatformTransactionManager manager,
                               AuditLogService audit) {
        this.payroll = payroll;
        this.lines = lines;
        this.deliveries = deliveries;
        this.pdf = pdf;
        this.client = client;
        this.transaction = new TransactionTemplate(manager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.audit = audit;
    }

    public PayslipEmailResponse send(Long runId, Long payslipId, String actorUsername) {
        // Freeze MIME first, then commit a send claim before the non-idempotent Gmail request.
        PayslipEmailDelivery delivery = Objects.requireNonNull(
                transaction.execute(status -> prepare(runId, payslipId, actorUsername)));
        if (delivery.getProviderId() != null) {
            return new PayslipEmailResponse(delivery.getProviderId(), true);
        }
        validatePending(delivery);
        String accessToken = client.accessToken();
        PayslipEmailDelivery claimed = Objects.requireNonNull(transaction.execute(status -> {
            lines.findByIdForUpdate(payslipId)
                    .orElseThrow(() -> new ResourceNotFoundException("Payslip not found"));
            PayslipEmailDelivery saved = deliveries.findById(payslipId)
                    .orElseThrow(() -> new ResourceNotFoundException("Payslip email request not found"));
            if (saved.getProviderId() != null) return saved;
            validatePending(saved);
            saved.setAttemptedAt(Instant.now());
            deliveries.saveAndFlush(saved);
            audit.record(actorUsername, AuditEntityType.PAYROLL_RUN, runId,
                    "PAYSLIP_EMAIL_ATTEMPTED", Map.of("payslipId", payslipId));
            return saved;
        }));
        if (claimed.getProviderId() != null) {
            return new PayslipEmailResponse(claimed.getProviderId(), true);
        }
        String providerId = client.send(claimed.getRequestJson(), accessToken);
        try {
            transaction.executeWithoutResult(status -> {
                lines.findByIdForUpdate(payslipId)
                        .orElseThrow(() -> new ResourceNotFoundException("Payslip not found"));
                PayslipEmailDelivery saved = deliveries.findById(payslipId)
                        .orElseThrow(() -> new ResourceNotFoundException("Payslip email request not found"));
                saved.setProviderId(providerId);
                deliveries.save(saved);
                audit.record(actorUsername, AuditEntityType.PAYROLL_RUN, runId,
                        "PAYSLIP_EMAIL_ACCEPTED", Map.of("payslipId", payslipId, "providerId", providerId));
            });
        } catch (DataAccessException | TransactionException exception) {
            log.error("Could not record Gmail acceptance for payslip {} ({})",
                    payslipId, exception.getClass().getSimpleName());
            throw new PayslipEmailException(
                    "Gmail accepted this email, but its status could not be saved; reconcile it in the sender's Sent folder");
        }
        return new PayslipEmailResponse(providerId, false);
    }

    private void validatePending(PayslipEmailDelivery delivery) {
        if (delivery.getAttemptedAt() != null) {
            throw new BusinessException(
                    "This payslip email was already attempted; reconcile its outcome in Gmail before sending again");
        }
        if (delivery.getSenderEmail() == null) {
            throw new BusinessException("A legacy email request exists; reconcile it with the previous provider before using Gmail");
        }
        if (!client.sender().equalsIgnoreCase(delivery.getSenderEmail())) {
            throw new BusinessException("The Gmail sender changed after preparation; reconcile the stored request before sending");
        }
    }

    private PayslipEmailDelivery prepare(Long runId, Long payslipId, String actorUsername) {
        var line = lines.findByIdForUpdate(payslipId)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found"));
        PayslipResponse slip = payroll.getAdminPayslip(runId, payslipId);
        var existing = deliveries.findById(payslipId);
        if (existing.isPresent()) return existing.get();
        String recipient = line.getEmployee().getEmail();
        if (recipient == null || !recipient.matches("^[^\\s@,;<>]+@[^\\s@,;<>]+\\.[^\\s@,;<>]+$")) {
            throw new BusinessException("The employee needs a valid registered email address before sending a payslip");
        }
        String from = client.sender();
        String subject = "Payslip for " + PayslipPdfService.periodLabel(slip) + " | " + slip.employer().companyName();
        String body = """
                Dear %s,

                Your payslip for %s from %s is available. Please find the PDF attached.

                Employee code: %s
                Pay period: %s to %s
                Payslip reference: %s
                Gross earnings: %s
                Total deductions: %s
                Net payable: %s
                Scheduled payout date: %s

                Please review the attached statement. For questions, contact your payroll team%s.
                This message confirms payslip availability, not completion of a bank transfer.

                Regards,
                Payroll Team
                %s

                Confidential: This email and attachment contain salary information intended only for the named employee.
                """.formatted(
                slip.employee().fullName(), PayslipPdfService.periodLabel(slip), slip.employer().companyName(),
                slip.employee().employeeCode(), slip.payPeriod().periodStart(), slip.payPeriod().periodEnd(),
                slip.payslipId(), PayslipPdfService.money(slip.grossEarnings(), slip.currency()),
                PayslipPdfService.money(slip.totalDeductions(), slip.currency()),
                PayslipPdfService.money(slip.netPayableAmount(), slip.currency()), slip.payPeriod().payoutDate(),
                slip.employer().contactEmail() == null || slip.employer().contactEmail().isBlank()
                        ? "" : " at " + slip.employer().contactEmail(), slip.employer().companyName());
        PayslipEmailDelivery delivery = new PayslipEmailDelivery();
        delivery.setPayslipId(payslipId);
        delivery.setMessageReference("payslip-" + UUID.randomUUID());
        delivery.setSenderEmail(from);
        delivery.setPreparedAt(Instant.now());
        delivery.setRequestJson(client.prepareRequest(recipient, subject, body, pdf.generate(slip),
                pdf.filename(slip), delivery.getMessageReference()));
        PayslipEmailDelivery saved = deliveries.saveAndFlush(delivery);
        audit.record(actorUsername, AuditEntityType.PAYROLL_RUN, runId,
                "PAYSLIP_EMAIL_PREPARED", Map.of("payslipId", payslipId));
        return saved;
    }
}
