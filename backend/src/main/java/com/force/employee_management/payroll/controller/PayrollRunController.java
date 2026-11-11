package com.force.employee_management.payroll.controller;

import com.force.employee_management.payroll.dto.PayrollRunLineUpdateRequest;
import com.force.employee_management.payroll.dto.PayrollRunRequest;
import com.force.employee_management.payroll.dto.PayrollRunResponse;
import com.force.employee_management.payroll.dto.PayslipResponse;
import com.force.employee_management.payroll.service.PayrollRunService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
public class PayrollRunController {

    private final PayrollRunService payrollRunService;

    public PayrollRunController(PayrollRunService payrollRunService) {
        this.payrollRunService = payrollRunService;
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/runs")
    public List<PayrollRunResponse> getRuns() {
        return payrollRunService.getRuns();
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping("/runs")
    @ResponseStatus(HttpStatus.CREATED)
    public PayrollRunResponse createRun(
            @Valid @RequestBody PayrollRunRequest request,
            Authentication authentication
    ) {
        return payrollRunService.createRun(request, authentication.getName());
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/runs/{runId}")
    public PayrollRunResponse getRun(@PathVariable Long runId) {
        return payrollRunService.getRun(runId);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping("/runs/{runId}/preview")
    public PayrollRunResponse previewRun(@PathVariable Long runId) {
        return payrollRunService.previewRun(runId);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @DeleteMapping("/runs/{runId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDraftRun(@PathVariable Long runId, Authentication authentication) {
        payrollRunService.deleteDraftRun(runId, authentication.getName());
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PutMapping("/runs/{runId}/employees/{employeeId}")
    public PayrollRunResponse updateLine(
            @PathVariable Long runId,
            @PathVariable Long employeeId,
            @Valid @RequestBody PayrollRunLineUpdateRequest request
    ) {
        return payrollRunService.updateLine(runId, employeeId, request);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping("/runs/{runId}/finalize")
    public PayrollRunResponse finalizeRun(
            @PathVariable Long runId,
            Authentication authentication
    ) {
        return payrollRunService.finalizeRun(runId, authentication.getName());
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/runs/{runId}/payslips/{payslipId}")
    public PayslipResponse getAdminPayslip(
            @PathVariable Long runId,
            @PathVariable Long payslipId
    ) {
        return payrollRunService.getAdminPayslip(runId, payslipId);
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me/payslips")
    public List<PayslipResponse> getMyPayslips(Authentication authentication) {
        return payrollRunService.getMyPayslips(authentication.getName());
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me/payslips/{payslipId}")
    public PayslipResponse getMyPayslip(
            @PathVariable Long payslipId,
            Authentication authentication
    ) {
        return payrollRunService.getMyPayslip(payslipId, authentication.getName());
    }
}
