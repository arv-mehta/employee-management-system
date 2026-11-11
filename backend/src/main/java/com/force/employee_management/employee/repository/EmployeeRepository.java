package com.force.employee_management.employee.repository;

import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface EmployeeRepository extends
        JpaRepository<Employee, Long>,
        JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByEmployeeCode(String employeeCode);

    Optional<Employee> findByMobileNumber(String mobileNumber);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByMobileNumber(String mobileNumber);

    long countByEmploymentStatus(EmployeeStatus employmentStatus);

    List<Employee> findAllByEmploymentStatus(EmployeeStatus employmentStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findByIdForUpdate(@Param("id") Long id);
}
