package com.force.employee_management.payroll.controller;

import com.force.employee_management.payroll.dto.EmployerProfileRequest;
import com.force.employee_management.payroll.dto.EmployerProfileResponse;
import com.force.employee_management.payroll.dto.PayrollConfigurationStatus;
import com.force.employee_management.payroll.dto.PayrollPolicyRequest;
import com.force.employee_management.payroll.dto.PayrollPolicyResponse;
import com.force.employee_management.payroll.service.EmployerProfileService;
import com.force.employee_management.payroll.service.PayrollPolicyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
public class PayrollConfigurationController {

    private final EmployerProfileService employerProfileService;
    private final PayrollPolicyService payrollPolicyService;

    public PayrollConfigurationController(
            EmployerProfileService employerProfileService,
            PayrollPolicyService payrollPolicyService
    ) {
        this.employerProfileService = employerProfileService;
        this.payrollPolicyService = payrollPolicyService;
    }

    @GetMapping("/employer-profile")
    public EmployerProfileResponse getEmployerProfile() {
        return employerProfileService.getMaskedProfile();
    }

    @GetMapping("/employer-profile/edit")
    public EmployerProfileResponse getEmployerProfileForEdit() {
        return employerProfileService.getProfileForEdit();
    }

    @PutMapping("/employer-profile")
    public EmployerProfileResponse saveEmployerProfile(
            @Valid @RequestBody EmployerProfileRequest request,
            Authentication authentication
    ) {
        return employerProfileService.saveProfile(request, authentication.getName());
    }

    @GetMapping("/policies")
    public List<PayrollPolicyResponse> getPolicyHistory() {
        return payrollPolicyService.getPolicyHistory();
    }

    @PostMapping("/policies")
    @ResponseStatus(HttpStatus.CREATED)
    public PayrollPolicyResponse createPolicyVersion(
            @Valid @RequestBody PayrollPolicyRequest request,
            Authentication authentication
    ) {
        return payrollPolicyService.createPolicyVersion(request, authentication.getName());
    }

    @GetMapping("/configuration-status")
    public PayrollConfigurationStatus getConfigurationStatus() {
        return payrollPolicyService.getConfigurationStatus();
    }
}
