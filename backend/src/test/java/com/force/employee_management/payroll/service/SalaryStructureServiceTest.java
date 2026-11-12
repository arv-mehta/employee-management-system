package com.force.employee_management.payroll.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.common.entity.Department;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.payroll.dto.SalaryStructureRequest;
import com.force.employee_management.payroll.dto.SalaryStructureResponse;
import com.force.employee_management.payroll.entity.SalaryComponentCode;
import com.force.employee_management.payroll.entity.SalaryStructure;
import com.force.employee_management.payroll.repository.SalaryStructureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalaryStructureServiceTest {

    @Mock
    private SalaryStructureRepository salaryStructureRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;

    private SalaryStructureService service;
    private Employee employee;

    @BeforeEach
    void setUp() {
        service = new SalaryStructureService(
                salaryStructureRepository,
                employeeRepository,
                userRepository,
                auditLogService
        );
        employee = new Employee();
        employee.setId(42L);
        employee.setEmployeeCode("EMP-42");
        employee.setFullName("Demo Employee");
        employee.setDesignation("Site Supervisor");
        employee.setDepartment(Department.CONSTRUCTION);
        employee.setSalaryType("MONTHLY");
        employee.setSalary(new BigDecimal("25000.00"));
        employee.setDateOfJoining(LocalDate.of(2020, 1, 1));
    }

    @Test
    void createsStructureAndClosesPreviousEffectivePeriod() {
        LocalDate newStart = LocalDate.of(2026, 8, 1);
        SalaryStructure previous = new SalaryStructure();
        previous.setEmployee(employee);
        previous.setEffectiveFrom(LocalDate.of(2025, 1, 1));
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of(previous));
        when(salaryStructureRepository.save(any(SalaryStructure.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalaryStructureResponse response = service.createStructure(
                42L,
                request(newStart, Map.of(
                        "BASIC", new BigDecimal("20000.00"),
                        "EMPLOYEE_PF", new BigDecimal("2000.00"),
                        "EMPLOYER_PF", new BigDecimal("2000.00")
                )),
                "admin"
        );

        assertEquals(newStart.minusDays(1), previous.getEffectiveTo());
        assertEquals(new BigDecimal("20000.00"), response.grossEarnings());
        assertEquals(new BigDecimal("18000.00"), response.estimatedNetPay());
        assertEquals(new BigDecimal("2000.00"), response.employerContributions());
        assertEquals(BigDecimal.ZERO.setScale(2), response.components().stream()
                .filter(component -> component.code() == SalaryComponentCode.HRA)
                .findFirst().orElseThrow().amount());
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<Map<String, Object>> auditDetails =
                org.mockito.ArgumentCaptor.forClass(Map.class);
        verify(auditLogService).record(
                eq("admin"),
                eq(AuditEntityType.EMPLOYEE),
                eq(42L),
                eq("SALARY_STRUCTURE_CREATED"),
                auditDetails.capture()
        );
        assertTrue(auditDetails.getValue().toString().contains("BASIC"));
        assertFalse(auditDetails.getValue().toString().contains("20000.00"));
    }

    @Test
    void rejectsNegativeAmountsWithoutSavingOrAuditing() {
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of());

        assertThrows(BusinessException.class, () -> service.createStructure(
                42L,
                request(LocalDate.of(2026, 8, 1), Map.of("BASIC", new BigDecimal("-1.00"))),
                "admin"
        ));

        verify(salaryStructureRepository, never()).save(any());
        verify(auditLogService, never()).record(anyString(), any(), any(), anyString(), anyMap());
    }

    @Test
    void rejectsWholeAmountsThatOverflowTheMoneyColumn() {
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of());

        assertThrows(BusinessException.class, () -> service.createStructure(
                42L,
                request(LocalDate.of(2026, 8, 1), Map.of("BASIC", new BigDecimal("1000000000000"))),
                "admin"
        ));
        verify(salaryStructureRepository, never()).save(any());
    }

    @Test
    void rejectsDeductionsThatExceedGrossEarnings() {
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of());

        assertThrows(BusinessException.class, () -> service.createStructure(
                42L,
                request(LocalDate.of(2026, 8, 1), Map.of(
                        "BASIC", new BigDecimal("1000.00"),
                        "EMPLOYEE_PF", new BigDecimal("1000.01")
                )),
                "admin"
        ));

        verify(salaryStructureRepository, never()).save(any());
        verify(auditLogService, never()).record(anyString(), any(), any(), anyString(), anyMap());
    }

    @Test
    void fillsGapBeforeEarliestStructureWithoutChangingLaterVersions() {
        SalaryStructure future = new SalaryStructure();
        future.setEmployee(employee);
        future.setEffectiveFrom(LocalDate.of(2026, 9, 1));
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of(future));
        when(salaryStructureRepository.save(any(SalaryStructure.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalaryStructureResponse response = service.createStructure(
                42L,
                request(LocalDate.of(2026, 8, 1), Map.of("BASIC", BigDecimal.ONE)),
                "admin"
        );

        assertEquals(LocalDate.of(2026, 8, 31), response.effectiveTo());
        assertNull(future.getEffectiveTo());
        assertEquals(LocalDate.of(2026, 9, 1), future.getEffectiveFrom());
        verify(auditLogService).record(eq("admin"), eq(AuditEntityType.EMPLOYEE), eq(42L),
                eq("SALARY_STRUCTURE_CREATED"), anyMap());
    }

    @Test
    void fillsGapBetweenExistingStructures() {
        SalaryStructure earlier = new SalaryStructure();
        earlier.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        earlier.setEffectiveTo(LocalDate.of(2026, 6, 30));
        SalaryStructure later = new SalaryStructure();
        later.setEffectiveFrom(LocalDate.of(2026, 9, 1));
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of(later, earlier));
        when(salaryStructureRepository.save(any(SalaryStructure.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalaryStructureResponse response = service.createStructure(
                42L, request(LocalDate.of(2026, 7, 1), Map.of("BASIC", BigDecimal.ONE)), "admin");

        assertEquals(LocalDate.of(2026, 8, 31), response.effectiveTo());
        assertEquals(LocalDate.of(2026, 6, 30), earlier.getEffectiveTo());
        assertNull(later.getEffectiveTo());
    }

    @Test
    void refusesCoveredDateAndDuplicateStartWhenLaterStructureExists() {
        SalaryStructure earlier = new SalaryStructure();
        earlier.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        earlier.setEffectiveTo(LocalDate.of(2026, 8, 31));
        SalaryStructure future = new SalaryStructure();
        future.setEffectiveFrom(LocalDate.of(2026, 9, 1));
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of(future, earlier));

        assertThrows(BusinessException.class, () -> service.createStructure(
                42L,
                request(LocalDate.of(2026, 8, 1), Map.of("BASIC", BigDecimal.ONE)),
                "admin"
        ));
        assertThrows(BusinessException.class, () -> service.createStructure(
                42L, request(LocalDate.of(2026, 9, 1), Map.of("BASIC", BigDecimal.ONE)), "admin"));
        assertEquals(LocalDate.of(2026, 8, 31), earlier.getEffectiveTo());
        verify(salaryStructureRepository, never()).save(any());
    }

    @Test
    void fillsSingleDayGapAndRejectsDateBeforeJoining() {
        SalaryStructure future = new SalaryStructure();
        future.setEffectiveFrom(LocalDate.of(2020, 1, 2));
        when(employeeRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(employee));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(42L))
                .thenReturn(List.of(future));
        when(salaryStructureRepository.save(any(SalaryStructure.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(BusinessException.class, () -> service.createStructure(
                42L, request(LocalDate.of(2019, 12, 31), Map.of("BASIC", BigDecimal.ONE)), "admin"));
        SalaryStructureResponse response = service.createStructure(
                42L, request(LocalDate.of(2020, 1, 1), Map.of("BASIC", BigDecimal.ONE)), "admin");
        assertEquals(LocalDate.of(2020, 1, 1), response.effectiveTo());
    }

    private SalaryStructureRequest request(LocalDate effectiveFrom, Map<String, BigDecimal> components) {
        SalaryStructureRequest request = new SalaryStructureRequest();
        request.setEffectiveFrom(effectiveFrom);
        request.setComponents(components);
        return request;
    }
}
