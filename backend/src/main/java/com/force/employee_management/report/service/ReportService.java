package com.force.employee_management.report.service;

import com.force.employee_management.attendance.entity.Attendance;
import com.force.employee_management.attendance.repository.AttendanceRepository;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.leave.entity.LeaveRequest;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import com.force.employee_management.report.dto.AttendanceReportResponse;
import com.force.employee_management.report.dto.EmployeeReportResponse;
import com.force.employee_management.report.dto.LeaveReportResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReportService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;

    public ReportService(
            EmployeeRepository employeeRepository,
            AttendanceRepository attendanceRepository,
            LeaveRequestRepository leaveRequestRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
    }

    @Transactional(readOnly = true)
    public List<EmployeeReportResponse> getEmployeeReport() {

        return employeeRepository.findAll()
                .stream()
                .map(this::mapEmployee)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceReportResponse> getAttendanceReport(
            LocalDate startDate,
            LocalDate endDate
    ) {

        validateDateRange(startDate, endDate);

        return attendanceRepository
                .findByAttendanceDateBetweenOrderByAttendanceDateDesc(
                        startDate,
                        endDate
                )
                .stream()
                .map(this::mapAttendance)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveReportResponse> getLeaveReport(
            LocalDate startDate,
            LocalDate endDate
    ) {

        validateDateRange(startDate, endDate);

        return leaveRequestRepository
                .findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateDesc(
                        endDate,
                        startDate
                )
                .stream()
                .map(this::mapLeave)
                .toList();
    }

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate
    ) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }
    }

    private EmployeeReportResponse mapEmployee(
            Employee employee
    ) {

        EmployeeReportResponse response =
                new EmployeeReportResponse();

        response.setId(employee.getId());
        response.setEmployeeCode(employee.getEmployeeCode());
        response.setFullName(employee.getFullName());
        response.setMobileNumber(employee.getMobileNumber());
        response.setEmail(employee.getEmail());
        response.setDesignation(employee.getDesignation());
        response.setDepartment(employee.getDepartment().getLabel());
        response.setSkillSet(employee.getSkillSet());
        response.setDateOfJoining(employee.getDateOfJoining());
        response.setEmploymentStatus(employee.getEmploymentStatus());
        response.setReportingManager(employee.getReportingManager());
        response.setWorkLocation(employee.getWorkLocation());

        return response;
    }

    private AttendanceReportResponse mapAttendance(
            Attendance attendance
    ) {

        Employee employee = attendance.getEmployee();

        AttendanceReportResponse response =
                new AttendanceReportResponse();

        response.setEmployeeId(employee.getId());
        response.setEmployeeCode(employee.getEmployeeCode());
        response.setEmployeeName(employee.getFullName());
        response.setDepartment(employee.getDepartment().getLabel());
        response.setDesignation(employee.getDesignation());

        response.setAttendanceDate(
                attendance.getAttendanceDate()
        );

        response.setCheckIn(
                attendance.getCheckIn()
        );

        response.setCheckOut(
                attendance.getCheckOut()
        );

        response.setStatus(
                attendance.getStatus()
        );

        return response;
    }

    private LeaveReportResponse mapLeave(
            LeaveRequest leave
    ) {

        Employee employee = leave.getEmployee();

        LeaveReportResponse response =
                new LeaveReportResponse();

        response.setId(leave.getId());

        response.setEmployeeId(employee.getId());
        response.setEmployeeCode(employee.getEmployeeCode());
        response.setEmployeeName(employee.getFullName());

        response.setDepartment(
                employee.getDepartment().getLabel()
        );

        response.setLeaveType(
                leave.getLeaveType()
        );

        response.setStartDate(
                leave.getStartDate()
        );

        response.setEndDate(
                leave.getEndDate()
        );

        response.setReason(
                leave.getReason()
        );

        response.setStatus(
                leave.getStatus()
        );

        if (leave.getApprovedBy() != null) {
            response.setApprovedByName(
                    leave.getApprovedBy().getFullName()
            );
        }

        return response;
    }
}
