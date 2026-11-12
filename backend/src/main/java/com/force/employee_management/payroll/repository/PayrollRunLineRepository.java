package com.force.employee_management.payroll.repository;

import com.force.employee_management.payroll.entity.PayrollRunLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PayrollRunLineRepository extends JpaRepository<PayrollRunLine, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select line from PayrollRunLine line where line.id = :id")
    Optional<PayrollRunLine> findByIdForUpdate(@Param("id") Long id);

    List<PayrollRunLine> findByPayrollRunIdOrderByEmployeeFullNameAsc(Long runId);

    Optional<PayrollRunLine> findByPayrollRunIdAndEmployeeId(Long runId, Long employeeId);

    @Modifying
    @Query("delete from PayrollRunLine line where line.payrollRun.id = :runId")
    void deleteByRunId(@Param("runId") Long runId);

    @Query("""
            select line from PayrollRunLine line
            where line.employee.id = :employeeId
            order by line.payrollRun.periodStart desc
            """)
    List<PayrollRunLine> findFinalizedByEmployeeId(@Param("employeeId") Long employeeId);
}
