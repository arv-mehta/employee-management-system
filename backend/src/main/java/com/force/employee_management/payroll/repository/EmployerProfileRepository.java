package com.force.employee_management.payroll.repository;

import com.force.employee_management.payroll.entity.EmployerProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EmployerProfileRepository extends JpaRepository<EmployerProfile, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select profile from EmployerProfile profile where profile.id = :id")
    Optional<EmployerProfile> findByIdForUpdate(@Param("id") Long id);
}
