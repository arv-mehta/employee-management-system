package com.force.employee_management.payroll.repository;

import com.force.employee_management.payroll.entity.PayslipEmailDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayslipEmailDeliveryRepository extends JpaRepository<PayslipEmailDelivery, Long> {
}
