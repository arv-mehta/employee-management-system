package com.force.employee_management.employee.dto;

import com.force.employee_management.common.entity.Department;
import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.common.entity.WorkerType;

import java.util.List;

public record EmployeeOptionsResponse(
        List<EmployeeListStatus> listStatuses,
        List<EmployeeStatus> employmentStatuses,
        List<Department> departments,
        List<WorkerType> workerTypes
) {
}
