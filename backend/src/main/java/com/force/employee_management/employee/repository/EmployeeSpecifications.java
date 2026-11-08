package com.force.employee_management.employee.repository;

import com.force.employee_management.common.entity.Department;
import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.common.entity.LeaveStatus;
import com.force.employee_management.common.entity.WorkerType;
import com.force.employee_management.employee.dto.EmployeeListStatus;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.leave.entity.LeaveRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    public static Specification<Employee> filters(
            EmployeeListStatus status,
            Department department,
            WorkerType workerType,
            LocalDate joinedFrom,
            LocalDate joinedTo,
            LocalDate today,
            String search
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status == EmployeeListStatus.ACTIVE) {
                predicates.add(criteriaBuilder.equal(
                        root.get("employmentStatus"),
                        EmployeeStatus.ACTIVE
                ));
            } else if (status == EmployeeListStatus.INACTIVE) {
                predicates.add(criteriaBuilder.equal(
                        root.get("employmentStatus"),
                        EmployeeStatus.INACTIVE
                ));
            } else if (status == EmployeeListStatus.ON_LEAVE) {
                predicates.add(criteriaBuilder.equal(
                        root.get("employmentStatus"),
                        EmployeeStatus.ACTIVE
                ));
                predicates.add(currentlyOnLeave(root, query, criteriaBuilder, today));
            }

            if (department != null) {
                predicates.add(criteriaBuilder.equal(root.get("department"), department));
            }

            if (workerType != null) {
                predicates.add(criteriaBuilder.equal(root.get("workerType"), workerType));
            }

            if (joinedFrom != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                        root.get("dateOfJoining"),
                        joinedFrom
                ));
            }

            if (joinedTo != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.get("dateOfJoining"),
                        joinedTo
                ));
            }

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("employeeCode")),
                                pattern
                        ),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("fullName")),
                                pattern
                        ),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("mobileNumber")),
                                pattern
                        ),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("designation")),
                                pattern
                        )
                ));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate currentlyOnLeave(
            jakarta.persistence.criteria.Root<Employee> employee,
            jakarta.persistence.criteria.CriteriaQuery<?> query,
            jakarta.persistence.criteria.CriteriaBuilder criteriaBuilder,
            LocalDate today
    ) {
        var subquery = query.subquery(Long.class);
        var leave = subquery.from(LeaveRequest.class);
        subquery.select(leave.get("id"))
                .where(
                        criteriaBuilder.equal(leave.get("employee"), employee),
                        criteriaBuilder.equal(leave.get("status"), LeaveStatus.APPROVED),
                        criteriaBuilder.lessThanOrEqualTo(leave.get("startDate"), today),
                        criteriaBuilder.greaterThanOrEqualTo(leave.get("endDate"), today)
                );
        return criteriaBuilder.exists(subquery);
    }
}
