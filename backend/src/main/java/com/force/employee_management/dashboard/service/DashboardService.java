package com.force.employee_management.dashboard.service;

import com.force.employee_management.attendance.entity.Attendance;
import com.force.employee_management.attendance.repository.AttendanceRepository;
import com.force.employee_management.common.entity.AttendanceStatus;
import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.common.entity.LeaveStatus;
import com.force.employee_management.dashboard.dto.*;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.document.repository.EmployeeDocumentRepository;
import com.force.employee_management.dashboard.dto.EmployeeDashboardResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;
    private final UserRepository userRepository;
    private final EmployeeDocumentRepository documentRepository;

    public DashboardService(
            EmployeeRepository employeeRepository,
            AttendanceRepository attendanceRepository,
            LeaveRequestRepository leaveRepository, UserRepository userRepository, EmployeeDocumentRepository documentRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
    }

    public DashboardResponse getDashboard() {

        LocalDate today = LocalDate.now();

        /*
         * ---------------------------------------------------------
         * Employee statistics
         * ---------------------------------------------------------
         */

        List<Employee> allEmployees = employeeRepository.findAll();

        long totalEmployees = allEmployees.size();

        long activeEmployees = allEmployees.stream()
                .filter(employee ->
                        employee.getEmploymentStatus() == EmployeeStatus.ACTIVE)
                .count();

        long inactiveEmployees = allEmployees.stream()
                .filter(employee ->
                        employee.getEmploymentStatus() == EmployeeStatus.INACTIVE)
                .count();

        long onLeaveToday = leaveRepository.findEmployeeIdsOnLeave(
                LeaveStatus.APPROVED,
                today
        ).size();

        EmployeeStats employeeStats = new EmployeeStats(
                totalEmployees,
                activeEmployees,
                inactiveEmployees,
                onLeaveToday
        );

        /*
         * ---------------------------------------------------------
         * Today's attendance
         * ---------------------------------------------------------
         */

        List<Attendance> todayAttendance =
                attendanceRepository.findByAttendanceDate(today);

        long present = todayAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.PRESENT)
                .count();

        long absent = todayAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.ABSENT)
                .count();

        long halfDay = todayAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.HALF_DAY)
                .count();

        long leave = todayAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.LEAVE)
                .count();

        long notMarked = Math.max(
                activeEmployees - present - absent - halfDay - leave,
                0
        );

        AttendanceStats attendanceStats = new AttendanceStats(
                present,
                absent,
                halfDay,
                leave,
                notMarked
        );

        /*
         * ---------------------------------------------------------
         * Leave statistics
         * ---------------------------------------------------------
         */

        YearMonth currentMonth = YearMonth.now();

        LocalDateTime monthStart = currentMonth
                .atDay(1)
                .atStartOfDay();

        long pending =
                leaveRepository.countByStatus(LeaveStatus.PENDING);

        long approvedThisMonth =
                leaveRepository.countByStatusAndCreatedAtGreaterThanEqual(
                        LeaveStatus.APPROVED,
                        monthStart
                );

        long rejectedThisMonth =
                leaveRepository.countByStatusAndCreatedAtGreaterThanEqual(
                        LeaveStatus.REJECTED,
                        monthStart
                );

        LeaveStats leaveStats = new LeaveStats(
                pending,
                approvedThisMonth,
                rejectedThisMonth
        );

        /*
         * ---------------------------------------------------------
         * Department breakdown
         * ---------------------------------------------------------
         */

        Map<String, Long> departmentBreakdown =
                allEmployees.stream()
                        .filter(employee -> employee.getDepartment() != null)
                        .collect(java.util.stream.Collectors.groupingBy(
                                employee -> employee.getDepartment().getLabel(),
                                LinkedHashMap::new,
                                java.util.stream.Collectors.counting()
                        ));

        /*
         * ---------------------------------------------------------
         * Designation breakdown
         * ---------------------------------------------------------
         */

        Map<String, Long> designationBreakdown =
                allEmployees.stream()
                        .filter(employee -> employee.getDesignation() != null)
                        .collect(java.util.stream.Collectors.groupingBy(
                                Employee::getDesignation,
                                LinkedHashMap::new,
                                java.util.stream.Collectors.counting()
                        ));

        return new DashboardResponse(
                employeeStats,
                attendanceStats,
                leaveStats,
                departmentBreakdown,
                designationBreakdown
        );
    }

    public EmployeeDashboardResponse getEmployeeDashboard(
            String username
    ) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Employee employee = user.getEmployee();

        if (employee == null) {
            throw new ResourceNotFoundException(
                    "Employee profile not linked to user"
            );
        }

        LocalDate today = LocalDate.now();

        /*
         * ---------------------------------------------------------
         * Today's attendance
         * ---------------------------------------------------------
         */

        String todayAttendance =
                attendanceRepository
                        .findByEmployeeIdAndAttendanceDate(
                                employee.getId(),
                                today
                        )
                        .map(attendance ->
                                attendance.getStatus().name())
                        .orElse("NOT_MARKED");


        /*
         * ---------------------------------------------------------
         * Monthly attendance
         * ---------------------------------------------------------
         */

        YearMonth currentMonth = YearMonth.now();

        LocalDate monthStart = currentMonth.atDay(1);
        LocalDate monthEnd = currentMonth.atEndOfMonth();

        long attendanceDaysThisMonth =
                attendanceRepository
                        .countByEmployeeIdAndAttendanceDateBetween(
                                employee.getId(),
                                monthStart,
                                monthEnd
                        );


        /*
         * ---------------------------------------------------------
         * Leave statistics
         * ---------------------------------------------------------
         */

        long pendingLeaves =
                leaveRepository.countByEmployeeIdAndStatus(
                        employee.getId(),
                        LeaveStatus.PENDING
                );

        long approvedLeavesThisMonth =
                leaveRepository
                        .countByEmployeeIdAndStatusAndCreatedAtGreaterThanEqual(
                                employee.getId(),
                                LeaveStatus.APPROVED,
                                currentMonth.atDay(1).atStartOfDay()
                        );


        /*
         * ---------------------------------------------------------
         * Documents
         * ---------------------------------------------------------
         */

        long totalDocuments =
                documentRepository.countByEmployeeId(
                        employee.getId()
                );


        return EmployeeDashboardResponse.builder()

                .employeeId(employee.getId())
                .employeeCode(employee.getEmployeeCode())
                .fullName(employee.getFullName())
                .designation(employee.getDesignation())
                .department(employee.getDepartment().getLabel())

                .todayAttendance(todayAttendance)
                .attendanceDaysThisMonth(attendanceDaysThisMonth)

                .pendingLeaves(pendingLeaves)
                .approvedLeavesThisMonth(approvedLeavesThisMonth)

                .totalDocuments(totalDocuments)

                .build();
    }
}
