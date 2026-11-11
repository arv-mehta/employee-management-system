package com.force.employee_management.leave.repository;

import com.force.employee_management.common.entity.LeaveStatus;
import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.leave.entity.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeIdOrderByStartDateDesc(Long employeeId);

    List<LeaveRequest> findAllByOrderByStartDateDesc();

    boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId,
            List<LeaveStatus> statuses,
            LocalDate endDate,
            LocalDate startDate
    );

    List<LeaveRequest>
    findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateDesc(
            LocalDate endDate,
            LocalDate startDate
    );

    List<LeaveRequest> findByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId,
            LeaveStatus status,
            LocalDate periodEnd,
            LocalDate periodStart
    );

    long countByStatus(LeaveStatus status);

    long countByStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            LeaveStatus status,
            LocalDate date1,
            LocalDate date2
    );

    @Query("""
            SELECT CASE WHEN COUNT(l) > 0 THEN true ELSE false END
            FROM LeaveRequest l
            WHERE l.employee.id = :employeeId
              AND l.employee.employmentStatus = :employmentStatus
              AND l.status = :status
              AND l.startDate <= :date
              AND l.endDate >= :date
            """)
    boolean existsOnLeave(
            @Param("employeeId") Long employeeId,
            @Param("employmentStatus") EmployeeStatus employmentStatus,
            @Param("status") LeaveStatus status,
            @Param("date") LocalDate date
    );

    @Query("""
            SELECT DISTINCT l.employee.id
            FROM LeaveRequest l
            WHERE l.status = :status
              AND l.startDate <= :date
              AND l.endDate >= :date
              AND l.employee.employmentStatus = com.force.employee_management.common.entity.EmployeeStatus.ACTIVE
            """)
    List<Long> findEmployeeIdsOnLeave(
            @Param("status") LeaveStatus status,
            @Param("date") LocalDate date
    );

    long countByStatusAndCreatedAtGreaterThanEqual(
            LeaveStatus status,
            LocalDateTime start
    );

    @Query("""
    SELECT COUNT(l)
    FROM LeaveRequest l
    WHERE l.status = :status
      AND l.startDate <= :date
      AND l.endDate >= :date
""")
    long countLeavesOverlappingDate(
            @Param("status") LeaveStatus status,
            @Param("date") LocalDate date
    );

    long countByEmployeeIdAndStatus(
            Long employeeId,
            LeaveStatus status
    );

    long countByEmployeeIdAndStatusAndCreatedAtGreaterThanEqual(
            Long employeeId,
            LeaveStatus status,
            LocalDateTime start
    );
}