package com.force.employee_management.attendance.controller;

import com.force.employee_management.attendance.dto.AttendanceRequest;
import com.force.employee_management.attendance.dto.AttendanceResponse;
import com.force.employee_management.attendance.service.AttendanceService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping
    public ResponseEntity<List<AttendanceResponse>> getAttendanceByDate(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {
        return ResponseEntity.ok(
                attendanceService.getAttendanceByDate(date)
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<AttendanceResponse>> getEmployeeAttendance(
            @PathVariable Long employeeId
    ) {
        return ResponseEntity.ok(
                attendanceService.getEmployeeAttendance(employeeId)
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping
    public ResponseEntity<AttendanceResponse> createAttendance(
            @Valid @RequestBody AttendanceRequest request
    ) {
        AttendanceResponse response =
                attendanceService.createAttendance(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<AttendanceResponse> updateAttendance(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceRequest request
    ) {
        return ResponseEntity.ok(
                attendanceService.updateAttendance(id, request)
        );
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me")
    public ResponseEntity<List<AttendanceResponse>> getMyAttendance(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                attendanceService.getAttendanceForUser(authentication.getName())
        );
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/me/check-in")
    public ResponseEntity<AttendanceResponse> checkIn(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                attendanceService.checkIn(authentication.getName())
        );
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping("/me/check-out")
    public ResponseEntity<AttendanceResponse> checkOut(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                attendanceService.checkOut(authentication.getName())
        );
    }
}