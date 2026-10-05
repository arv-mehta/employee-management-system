package com.force.employee_management.leave.controller;

import com.force.employee_management.leave.dto.LeaveRequestDto;
import com.force.employee_management.leave.dto.LeaveResponse;
import com.force.employee_management.leave.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping
    public ResponseEntity<List<LeaveResponse>> getAllLeaves() {
        return ResponseEntity.ok(leaveService.getAllLeaves());
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<LeaveResponse>> getEmployeeLeaves(
            @PathVariable Long employeeId
    ) {
        return ResponseEntity.ok(
                leaveService.getEmployeeLeaves(employeeId)
        );
    }

    @PostMapping
    public ResponseEntity<LeaveResponse> applyLeave(
            @Valid @RequestBody LeaveRequestDto request
    ) {
        return ResponseEntity.ok(
                leaveService.applyLeave(request)
        );
    }

    @PatchMapping("/{leaveId}/approve")
    public ResponseEntity<LeaveResponse> approveLeave(
            @PathVariable Long leaveId,
            @RequestParam Long approvedBy
    ) {
        return ResponseEntity.ok(
                leaveService.approveLeave(leaveId, approvedBy)
        );
    }

    @PatchMapping("/{leaveId}/reject")
    public ResponseEntity<LeaveResponse> rejectLeave(
            @PathVariable Long leaveId,
            @RequestParam Long rejectedBy
    ) {
        return ResponseEntity.ok(
                leaveService.rejectLeave(leaveId, rejectedBy)
        );
    }
}