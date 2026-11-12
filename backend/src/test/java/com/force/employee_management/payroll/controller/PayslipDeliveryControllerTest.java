package com.force.employee_management.payroll.controller;

import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.payroll.service.PayrollRunService;
import com.force.employee_management.payroll.service.PayslipEmailService;
import com.force.employee_management.payroll.service.PayslipPdfService;
import com.force.employee_management.payroll.service.PayslipTestData;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PayslipDeliveryControllerTest {
    @Test
    void returnsPrivatePdfAttachmentFromFinalizedSnapshotOnly() {
        PayrollRunService payroll = mock(PayrollRunService.class);
        PayslipPdfService pdf = mock(PayslipPdfService.class);
        PayslipDeliveryController controller = new PayslipDeliveryController(payroll, pdf, mock(PayslipEmailService.class));
        var snapshot = PayslipTestData.slip();
        when(payroll.getAdminPayslip(12L, 44L)).thenReturn(snapshot);
        when(pdf.generate(snapshot)).thenReturn(new byte[]{1, 2, 3});
        when(pdf.filename(snapshot)).thenReturn("payslip-2026-11-44.pdf");
        var response = controller.download(12L, 44L);
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertEquals("payslip-2026-11-44.pdf", response.getHeaders().getContentDisposition().getFilename());
        assertArrayEquals(new byte[]{1, 2, 3}, response.getBody());
        when(payroll.getAdminPayslip(12L, 45L)).thenThrow(new ResourceNotFoundException("Payslip not found"));
        assertThrows(ResourceNotFoundException.class, () -> controller.download(12L, 45L));
        verify(pdf, times(1)).generate(any());
    }
}
