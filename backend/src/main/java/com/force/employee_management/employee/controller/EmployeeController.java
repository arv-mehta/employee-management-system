package com.force.employee_management.employee.controller;

import com.force.employee_management.employee.dto.EmployeeRequest;
import com.force.employee_management.employee.dto.EmployeeBankDetailsRequest;
import com.force.employee_management.employee.dto.EmployeeBankDetailsResponse;
import com.force.employee_management.employee.dto.EmployeeListStatus;
import com.force.employee_management.employee.dto.EmployeeOptionsResponse;
import com.force.employee_management.employee.dto.EmployeeResponse;
import com.force.employee_management.employee.dto.EmployeeStatusSummary;
import com.force.employee_management.employee.service.EmployeeService;
import com.force.employee_management.employee.service.EmployeeBankDetailsService;
import com.force.employee_management.common.entity.Department;
import com.force.employee_management.common.entity.WorkerType;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeBankDetailsService employeeBankDetailsService;

    public EmployeeController(
            EmployeeService employeeService,
            EmployeeBankDetailsService employeeBankDetailsService
    ) {
        this.employeeService = employeeService;
        this.employeeBankDetailsService = employeeBankDetailsService;
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping
    public ResponseEntity<EmployeeResponse> createEmployee(
            @Valid @RequestBody EmployeeRequest request,
            Authentication authentication
    ) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(employeeService.createEmployee(request, authentication.getName()));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> getAllEmployees(
            @RequestParam(defaultValue = "ALL") EmployeeListStatus status,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) WorkerType workerType,
            @RequestParam(required = false) LocalDate joinedFrom,
            @RequestParam(required = false) LocalDate joinedTo,
            @RequestParam(required = false) String search
    ) {

        return ResponseEntity.ok(employeeService.getAllEmployees(
                status,
                department == null || "ALL".equalsIgnoreCase(department)
                        ? null
                        : Department.fromValue(department),
                workerType,
                joinedFrom,
                joinedTo,
                search
        ));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/status-counts")
    public ResponseEntity<EmployeeStatusSummary> getEmployeeStatusCounts() {
        return ResponseEntity.ok(employeeService.getStatusSummary());
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/options")
    public ResponseEntity<EmployeeOptionsResponse> getEmployeeOptions() {
        return ResponseEntity.ok(employeeService.getOptions());
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'EMPLOYEE')")
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getEmployeeById(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(employeeService.getEmployeeForUser(id, authentication.getName()));
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me/bank-details")
    public ResponseEntity<EmployeeBankDetailsResponse> getMyBankDetails(Authentication authentication) {
        return ResponseEntity.ok(employeeBankDetailsService.getMyBankDetails(authentication.getName()));
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me/bank-details/edit")
    public ResponseEntity<EmployeeBankDetailsResponse> getMyBankDetailsForEdit(Authentication authentication) {
        return ResponseEntity.ok(employeeBankDetailsService.getMyBankDetailsForEdit(authentication.getName()));
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PutMapping("/me/bank-details")
    public ResponseEntity<EmployeeBankDetailsResponse> updateMyBankDetails(
            @Valid @RequestBody EmployeeBankDetailsRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                employeeBankDetailsService.updateMyBankDetails(request, authentication.getName())
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/{id}/bank-details")
    public ResponseEntity<EmployeeBankDetailsResponse> getEmployeeBankDetails(@PathVariable Long id) {
        return ResponseEntity.ok(employeeBankDetailsService.getEmployeeBankDetails(id));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/{id}/bank-details/edit")
    public ResponseEntity<EmployeeBankDetailsResponse> getEmployeeBankDetailsForEdit(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(employeeBankDetailsService.getEmployeeBankDetailsForEdit(id));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PutMapping("/{id}/bank-details")
    public ResponseEntity<EmployeeBankDetailsResponse> updateEmployeeBankDetails(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeBankDetailsRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                employeeBankDetailsService.updateEmployeeBankDetails(id, request, authentication.getName())
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                employeeService.updateEmployee(id, request, authentication.getName())
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivateEmployee(
            @PathVariable Long id,
            Authentication authentication
    ) {

        employeeService.deactivateEmployee(id, authentication.getName());

        return ResponseEntity.noContent().build();
    }
}
