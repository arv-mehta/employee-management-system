package com.force.employee_management.payroll.controller;

import com.force.employee_management.payroll.dto.PayslipEmailResponse;
import com.force.employee_management.payroll.dto.PayslipResponse;
import com.force.employee_management.payroll.service.PayrollRunService;
import com.force.employee_management.payroll.service.PayslipEmailService;
import com.force.employee_management.payroll.service.PayslipPdfService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payroll/runs/{runId}/payslips/{payslipId}")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
public class PayslipDeliveryController {
    private final PayrollRunService payroll;
    private final PayslipPdfService pdf;
    private final PayslipEmailService email;

    public PayslipDeliveryController(PayrollRunService payroll, PayslipPdfService pdf, PayslipEmailService email) {
        this.payroll = payroll;
        this.pdf = pdf;
        this.email = email;
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> download(@PathVariable Long runId, @PathVariable Long payslipId) {
        PayslipResponse slip = payroll.getAdminPayslip(runId, payslipId);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header("Content-Disposition", ContentDisposition.attachment().filename(pdf.filename(slip)).build().toString())
                .body(pdf.generate(slip));
    }

    @PostMapping("/email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PayslipEmailResponse send(@PathVariable Long runId, @PathVariable Long payslipId,
                                    Authentication authentication) {
        return email.send(runId, payslipId, authentication.getName());
    }
}
