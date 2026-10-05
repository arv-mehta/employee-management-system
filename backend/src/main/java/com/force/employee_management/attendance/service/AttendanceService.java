package com.force.employee_management.attendance.service;

import com.force.employee_management.attendance.dto.AttendanceRequest;
import com.force.employee_management.attendance.dto.AttendanceResponse;
import com.force.employee_management.attendance.entity.Attendance;
import com.force.employee_management.attendance.repository.AttendanceRepository;
import com.force.employee_management.common.entity.AttendanceStatus;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            EmployeeRepository employeeRepository
    ) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendanceByDate(LocalDate date) {
        return attendanceRepository.findByAttendanceDate(date)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getEmployeeAttendance(Long employeeId) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new RuntimeException("Employee not found: " + employeeId);
        }

        return attendanceRepository
                .findByEmployeeIdOrderByAttendanceDateDesc(employeeId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public AttendanceResponse createAttendance(AttendanceRequest request) {
        if (attendanceRepository.existsByEmployeeIdAndAttendanceDate(
                request.getEmployeeId(),
                request.getAttendanceDate()
        )) {
            throw new IllegalArgumentException(
                    "Attendance already exists for this employee on this date"
            );
        }

        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Employee not found: " + request.getEmployeeId()
                        )
                );

        validateAttendance(request);

        Attendance attendance = new Attendance();
        attendance.setEmployee(employee);
        attendance.setAttendanceDate(request.getAttendanceDate());
        attendance.setCheckIn(request.getCheckIn());
        attendance.setCheckOut(request.getCheckOut());
        attendance.setStatus(AttendanceStatus.valueOf(request.getStatus().toUpperCase()));

        return mapToResponse(attendanceRepository.save(attendance));
    }

    @Transactional
    public AttendanceResponse updateAttendance(
            Long attendanceId,
            AttendanceRequest request
    ) {
        Attendance attendance = attendanceRepository.findById(attendanceId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Attendance record not found: " + attendanceId
                        )
                );

        if (!attendance.getEmployee().getId().equals(request.getEmployeeId())) {
            throw new IllegalArgumentException(
                    "Changing the employee on an existing attendance record is not allowed"
            );
        }

        if (!attendance.getAttendanceDate().equals(request.getAttendanceDate())) {
            throw new IllegalArgumentException(
                    "Changing the date of an existing attendance record is not allowed"
            );
        }

        validateAttendance(request);

        attendance.setCheckIn(request.getCheckIn());
        attendance.setCheckOut(request.getCheckOut());
        attendance.setStatus(AttendanceStatus.valueOf(request.getStatus().toUpperCase()));

        return mapToResponse(attendanceRepository.save(attendance));
    }

    private void validateAttendance(AttendanceRequest request) {
        String status = request.getStatus();

        if (status == null ||
                !List.of("PRESENT", "ABSENT", "HALF_DAY", "LEAVE", "HOLIDAY")
                        .contains(status.toUpperCase())) {
            throw new IllegalArgumentException("Invalid attendance status");
        }

        if ("ABSENT".equalsIgnoreCase(status)
                || "LEAVE".equalsIgnoreCase(status)
                || "HOLIDAY".equalsIgnoreCase(status)) {

            if (request.getCheckIn() != null || request.getCheckOut() != null) {
                throw new IllegalArgumentException(
                        "Check-in and check-out must be empty for " + status
                );
            }
        }

        if (request.getCheckIn() != null
                && request.getCheckOut() != null
                && request.getCheckOut().isBefore(request.getCheckIn())) {
            throw new IllegalArgumentException(
                    "Check-out cannot be earlier than check-in"
            );
        }
    }

    private AttendanceResponse mapToResponse(Attendance attendance) {
        AttendanceResponse response = new AttendanceResponse();

        response.setId(attendance.getId());
        response.setEmployeeId(attendance.getEmployee().getId());
        response.setEmployeeCode(attendance.getEmployee().getEmployeeCode());
        response.setEmployeeName(attendance.getEmployee().getFullName());
        response.setDesignation(attendance.getEmployee().getDesignation());
        response.setDepartment(attendance.getEmployee().getDepartment());
        response.setAttendanceDate(attendance.getAttendanceDate());
        response.setCheckIn(attendance.getCheckIn());
        response.setCheckOut(attendance.getCheckOut());
        response.setStatus(attendance.getStatus());
        response.setCreatedAt(attendance.getCreatedAt());
        response.setUpdatedAt(attendance.getUpdatedAt());

        return response;
    }
}