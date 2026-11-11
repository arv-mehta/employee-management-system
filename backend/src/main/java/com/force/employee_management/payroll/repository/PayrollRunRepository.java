package com.force.employee_management.payroll.repository;

import com.force.employee_management.payroll.entity.PayrollRun;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, Long> {

    Optional<PayrollRun> findByYearAndMonth(int year, int month);

    List<PayrollRun> findAllByOrderByPeriodStartDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select run from PayrollRun run where run.id = :id")
    Optional<PayrollRun> findByIdForUpdate(@Param("id") Long id);
}
