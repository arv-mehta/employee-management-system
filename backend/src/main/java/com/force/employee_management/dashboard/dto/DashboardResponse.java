package com.force.employee_management.dashboard.dto;

import java.util.Map;

public class DashboardResponse {

    private EmployeeStats employeeStats;
    private AttendanceStats attendanceStats;
    private LeaveStats leaveStats;

    private Map<String, Long> departmentBreakdown;
    private Map<String, Long> designationBreakdown;

    // Generate getters/setters using IntelliJ

    public DashboardResponse() {
    }

    public DashboardResponse(
            EmployeeStats employeeStats,
            AttendanceStats attendanceStats,
            LeaveStats leaveStats,
            Map<String, Long> departmentBreakdown,
            Map<String, Long> designationBreakdown
    ) {
        this.employeeStats = employeeStats;
        this.attendanceStats = attendanceStats;
        this.leaveStats = leaveStats;
        this.departmentBreakdown = departmentBreakdown;
        this.designationBreakdown = designationBreakdown;
    }

    public EmployeeStats getEmployeeStats() {
        return employeeStats;
    }

    public void setEmployeeStats(EmployeeStats employeeStats) {
        this.employeeStats = employeeStats;
    }

    public AttendanceStats getAttendanceStats() {
        return attendanceStats;
    }

    public void setAttendanceStats(AttendanceStats attendanceStats) {
        this.attendanceStats = attendanceStats;
    }

    public LeaveStats getLeaveStats() {
        return leaveStats;
    }

    public void setLeaveStats(LeaveStats leaveStats) {
        this.leaveStats = leaveStats;
    }

    public Map<String, Long> getDepartmentBreakdown() {
        return departmentBreakdown;
    }

    public void setDepartmentBreakdown(Map<String, Long> departmentBreakdown) {
        this.departmentBreakdown = departmentBreakdown;
    }

    public Map<String, Long> getDesignationBreakdown() {
        return designationBreakdown;
    }

    public void setDesignationBreakdown(Map<String, Long> designationBreakdown) {
        this.designationBreakdown = designationBreakdown;
    }
}