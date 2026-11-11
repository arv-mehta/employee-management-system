package com.force.employee_management.payroll.controller;

import com.force.employee_management.payroll.dto.SalaryStructureRequest;
import com.force.employee_management.payroll.dto.SalaryStructureResponse;
import com.force.employee_management.payroll.service.SalaryStructureService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
public class SalaryStructureController {

    private final SalaryStructureService salaryStructureService;

    public SalaryStructureController(SalaryStructureService salaryStructureService) {
        this.salaryStructureService = salaryStructureService;
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/employees/{employeeId}/salary-structures")
    public List<SalaryStructureResponse> getEmployeeStructures(@PathVariable Long employeeId) {
        return salaryStructureService.getEmployeeStructures(employeeId);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping("/employees/{employeeId}/salary-structures")
    @ResponseStatus(HttpStatus.CREATED)
    public SalaryStructureResponse createSalaryStructure(
            @PathVariable Long employeeId,
            @Valid @RequestBody SalaryStructureRequest request,
            Authentication authentication
    ) {
        return salaryStructureService.createStructure(employeeId, request, authentication.getName());
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me/salary-structure")
    public SalaryStructureResponse getMyCurrentStructure(Authentication authentication) {
        return salaryStructureService.getMyCurrentStructure(authentication.getName());
    }
}
