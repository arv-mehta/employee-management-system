package com.force.employee_management.payroll.repository;

import com.force.employee_management.payroll.entity.PayrollPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PayrollPolicyRepository extends JpaRepository<PayrollPolicy, Long> {

    List<PayrollPolicy> findAllByOrderByEffectiveFromDesc();
}
