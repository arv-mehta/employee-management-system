package com.force.employee_management.payroll.repository;

import com.force.employee_management.payroll.entity.SalaryStructure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, Long> {

    List<SalaryStructure> findByEmployeeIdOrderByEffectiveFromDesc(Long employeeId);

    Optional<SalaryStructure> findFirstByEmployeeIdOrderByEffectiveFromDesc(Long employeeId);
}
