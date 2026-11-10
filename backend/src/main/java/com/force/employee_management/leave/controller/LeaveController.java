package com.force.employee_management.leave.controller;

import com.force.employee_management.leave.dto.LeaveRequestDto;
import com.force.employee_management.leave.dto.LeaveResponse;
import com.force.employee_management.leave.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    // =========================
    // ADMIN APIs
    // =========================

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping
    public ResponseEntity<List<LeaveResponse>> getAllLeaves() {

        return ResponseEntity.ok(
                leaveService.getAllLeaves()
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<LeaveResponse>> getEmployeeLeaves(
            @PathVariable Long employeeId
    ) {

        return ResponseEntity.ok(
                leaveService.getEmployeeLeaves(employeeId)
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping
    public ResponseEntity<LeaveResponse> applyLeave(
            @Validated(LeaveRequestDto.AdminRequest.class) @RequestBody LeaveRequestDto request
    ) {

        return ResponseEntity.ok(
                leaveService.applyLeave(request)
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PatchMapping("/{leaveId}/approve")
    public ResponseEntity<LeaveResponse> approveLeave(
            @PathVariable Long leaveId,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                leaveService.approveLeave(leaveId, authentication.getName())
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PatchMapping("/{leaveId}/reject")
    public ResponseEntity<LeaveResponse> rejectLeave(
            @PathVariable Long leaveId,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                leaveService.rejectLeave(leaveId, authentication.getName())
        );
    }

    // =========================
    // EMPLOYEE SELF-SERVICE APIs
    // =========================

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me")
    public ResponseEntity<List<LeaveResponse>> getMyLeaves(
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                leaveService.getLeavesForUser(
                        authentication.getName()
                )
        );
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/me")
    public ResponseEntity<LeaveResponse> applyMyLeave(
            @Valid @RequestBody LeaveRequestDto request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                leaveService.applyLeaveForUser(
                        request,
                        authentication.getName()
                )
        );
    }
}