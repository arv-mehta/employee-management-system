package com.force.employee_management.dashboard.service;

import com.force.employee_management.attendance.entity.Attendance;
import com.force.employee_management.attendance.repository.AttendanceRepository;
import com.force.employee_management.common.entity.AttendanceStatus;
import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.common.entity.LeaveStatus;
import com.force.employee_management.dashboard.dto.AttendanceStats;
import com.force.employee_management.dashboard.dto.DashboardResponse;
import com.force.employee_management.dashboard.dto.EmployeeStats;
import com.force.employee_management.dashboard.dto.LeaveStats;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;

    public DashboardService(
            EmployeeRepository employeeRepository,
            AttendanceRepository attendanceRepository,
            LeaveRequestRepository leaveRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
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

        long onLeaveToday = leaveRepository.countLeavesOverlappingDate(
                LeaveStatus.APPROVED,
                today
        );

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
                                Employee::getDepartment,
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
}
