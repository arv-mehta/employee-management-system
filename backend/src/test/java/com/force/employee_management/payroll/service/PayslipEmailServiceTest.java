package com.force.employee_management.payroll.service;

import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.payroll.entity.PayrollRunLine;
import com.force.employee_management.payroll.entity.PayslipEmailDelivery;
import com.force.employee_management.payroll.repository.PayrollRunLineRepository;
import com.force.employee_management.payroll.repository.PayslipEmailDeliveryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.Properties;
import java.io.ByteArrayInputStream;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PayslipEmailServiceTest {
    private final PayrollRunService payroll = mock(PayrollRunService.class);
    private final PayrollRunLineRepository lines = mock(PayrollRunLineRepository.class);
    private final PayslipEmailDeliveryRepository deliveries = mock(PayslipEmailDeliveryRepository.class);
    private final GmailEmailClient client = spy(new GmailEmailClient(
            RestClient.builder(), "payroll@example.test", "test-client", "test-secret", "test-refresh"));
    private final PayslipPdfService pdf = mock(PayslipPdfService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private PayslipEmailService service;
    private Employee employee;
    private PayslipEmailDelivery saved;
    private PlatformTransactionManager manager;

    @BeforeEach
    void setUp() {
        manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        service = new PayslipEmailService(payroll, lines, deliveries, pdf, client, manager, audit);
        employee = new Employee();
        employee.setEmail("employee@example.test");
        PayrollRunLine line = new PayrollRunLine();
        line.setEmployee(employee);
        when(lines.findByIdForUpdate(44L)).thenReturn(Optional.of(line));
        when(payroll.getAdminPayslip(12L, 44L)).thenReturn(PayslipTestData.slip());
        when(deliveries.findById(44L)).thenAnswer(invocation -> Optional.ofNullable(saved));
        when(deliveries.saveAndFlush(any())).thenAnswer(invocation -> saved = invocation.getArgument(0));
        doReturn("test-access").when(client).accessToken();
        when(pdf.generate(any())).thenReturn(new byte[]{1, 2, 3});
        when(pdf.filename(any())).thenReturn("payslip-2026-11-44.pdf");
    }

    @Test
    void freezesRegisteredRecipientBodyAndAttachmentAndAvoidsDuplicateSends() throws Exception {
        doReturn("accepted-1").when(client).send(anyString(), anyString());
        var result = service.send(12L, 44L, "admin");
        assertEquals("accepted-1", result.providerId());
        var payload = mapper.readTree(saved.getRequestJson());
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()), new ByteArrayInputStream(
                Base64.getUrlDecoder().decode(payload.get("raw").asText())));
        assertEquals("employee@example.test", message.getAllRecipients()[0].toString());
        assertEquals("Payslip for November 2026 | Demo Employer", message.getSubject());
        MimeMultipart multipart = (MimeMultipart) message.getContent();
        String text = (String) multipart.getBodyPart(0).getContent();
        for (String value : new String[]{"Dear Demo Employee", "EMP001", "2026-11-01", "2026-11-30",
                "BT-202611-EMP001", "INR 30000.00", "INR 3000.00", "INR 27000.00", "payroll@example.test",
                "not completion of a bank transfer", "Confidential"}) {
            assertTrue(text.contains(value), value);
        }
        assertArrayEquals(new byte[]{1, 2, 3}, multipart.getBodyPart(1).getInputStream().readAllBytes());
        assertTrue(service.send(12L, 44L, "admin").alreadyAccepted());
        verify(client, times(1)).send(anyString(), anyString());
        var order = inOrder(deliveries, manager, client);
        order.verify(deliveries).saveAndFlush(any());
        order.verify(manager).commit(any());
        order.verify(client).accessToken();
        order.verify(deliveries).saveAndFlush(any());
        order.verify(manager).commit(any());
        order.verify(client).send(anyString(), anyString());
        assertNotNull(saved.getAttemptedAt());
    }

    @Test
    void failedGmailSendBlocksRetryBecauseGmailHasNoIdempotencyGuarantee() {
        doThrow(new PayslipEmailException("uncertain")).when(client).send(anyString(), anyString());
        assertThrows(PayslipEmailException.class, () -> service.send(12L, 44L, "admin"));
        String payload = saved.getRequestJson();
        employee.setEmail("changed@example.test");
        var error = assertThrows(BusinessException.class, () -> service.send(12L, 44L, "admin"));
        assertTrue(error.getMessage().contains("reconcile"));
        verify(client, times(1)).send(payload, "test-access");
        assertNotNull(saved.getAttemptedAt());
        assertNull(saved.getProviderId());
    }

    @Test
    void rejectsLegacyProviderRequestsRatherThanSendingThemWithGmail() {
        saved = new PayslipEmailDelivery();
        assertThrows(BusinessException.class, () -> service.send(12L, 44L, "admin"));
        verify(client, never()).send(any(), any());
    }

    @Test
    void tokenRefreshFailureIsSafelyRetryableWithFrozenRecipientAndMime() {
        doThrow(new PayslipEmailException("authorization failed")).when(client).accessToken();
        assertThrows(PayslipEmailException.class, () -> service.send(12L, 44L, "admin"));
        String payload = saved.getRequestJson();
        assertNull(saved.getAttemptedAt());
        employee.setEmail("changed@example.test");
        doReturn("test-access").when(client).accessToken();
        doReturn("accepted-1").when(client).send(payload, "test-access");
        service.send(12L, 44L, "admin");
        verify(client, times(1)).send(payload, "test-access");
    }

    @Test
    void concurrentSendClaimPreventsAnotherNetworkSend() {
        when(deliveries.findById(44L)).thenAnswer(invocation -> Optional.ofNullable(saved))
                .thenAnswer(invocation -> {
                    saved.setAttemptedAt(Instant.now());
                    return Optional.of(saved);
                });
        assertThrows(BusinessException.class, () -> service.send(12L, 44L, "admin"));
        verify(client, never()).send(any(), any());
    }

    @Test
    void changedSenderCannotSendFrozenMessageFromAnotherAccount() {
        saved = new PayslipEmailDelivery();
        saved.setSenderEmail("different@example.test");
        assertThrows(BusinessException.class, () -> service.send(12L, 44L, "admin"));
        verify(client, never()).accessToken();
        verify(client, never()).send(any(), any());
    }

    @Test
    void acceptancePersistenceFailureExplicitlyReportsThatGmailAlreadyAccepted() {
        doReturn("accepted-1").when(client).send(anyString(), anyString());
        when(deliveries.save(any())).thenThrow(new org.springframework.dao.DataAccessResourceFailureException("database unavailable"));
        var error = assertThrows(PayslipEmailException.class, () -> service.send(12L, 44L, "admin"));
        assertTrue(error.getMessage().contains("Gmail accepted"));
        assertTrue(error.getMessage().contains("reconcile"));
        assertNotNull(saved.getAttemptedAt());
        verify(client, times(1)).send(anyString(), anyString());
    }

    @Test
    void rejectsMissingEmailDraftAndUnconfiguredTransportBeforePreparingDelivery() {
        employee.setEmail(null);
        assertThrows(BusinessException.class, () -> service.send(12L, 44L, "admin"));
        employee.setEmail("employee@example.test");
        doThrow(new BusinessException("not configured")).when(client).sender();
        assertThrows(BusinessException.class, () -> service.send(12L, 44L, "admin"));
        when(payroll.getAdminPayslip(12L, 44L)).thenThrow(new ResourceNotFoundException("Payslip not found"));
        assertThrows(ResourceNotFoundException.class, () -> service.send(12L, 44L, "admin"));
        verify(deliveries, never()).saveAndFlush(any());
        verify(client, never()).send(any(), any());
    }

    @Test
    void rejectsInjectedRecipientListsAndKeepsPayrollSnapshotUnchanged() {
        employee.setEmail("first@example.test,second@example.test");
        assertThrows(BusinessException.class, () -> service.send(12L, 44L, "admin"));
        verify(deliveries, never()).saveAndFlush(any());
        verify(lines, never()).save(any());
    }
}
