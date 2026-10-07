package com.force.employee_management.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class EmployeeDashboardResponse {

    private Long employeeId;
    private String employeeCode;
    private String fullName;
    private String designation;
    private String department;

    private String todayAttendance;
    private long attendanceDaysThisMonth;

    private long pendingLeaves;
    private long approvedLeavesThisMonth;

    private long totalDocuments;
}
