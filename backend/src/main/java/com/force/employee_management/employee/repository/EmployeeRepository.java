package com.force.employee_management.employee.repository;

import com.force.employee_management.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmployeeCode(String employeeCode);

    Optional<Employee> findByMobileNumber(String mobileNumber);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByMobileNumber(String mobileNumber);
}
