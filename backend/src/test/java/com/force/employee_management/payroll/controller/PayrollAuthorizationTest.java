package com.force.employee_management.payroll.controller;

import com.force.employee_management.payroll.service.EmployerProfileService;
import com.force.employee_management.payroll.service.PayrollPolicyService;
import com.force.employee_management.payroll.service.PayrollRunService;
import com.force.employee_management.payroll.service.SalaryStructureService;
import com.force.employee_management.payroll.service.PayslipEmailService;
import com.force.employee_management.payroll.service.PayslipPdfService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PayrollAuthorizationTest {

    private AnnotationConfigApplicationContext context;
    private PayrollRunService runService;
    private SalaryStructureService salaryService;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(MethodSecurityConfiguration.class);
        runService = context.getBean(PayrollRunService.class);
        salaryService = context.getBean(SalaryStructureService.class);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        context.close();
    }

    @Test
    void employeeCannotAccessAdminPayrollOperations() {
        Authentication employee = authenticate("employee", "ROLE_EMPLOYEE");
        PayrollRunController runs = context.getBean(PayrollRunController.class);
        SalaryStructureController salaries = context.getBean(SalaryStructureController.class);
        PayrollConfigurationController settings = context.getBean(PayrollConfigurationController.class);

        assertThrows(AccessDeniedException.class, () -> runs.deleteDraftRun(12L, employee));
        assertThrows(AccessDeniedException.class, () -> runs.getRuns());
        assertThrows(AccessDeniedException.class, () -> salaries.getEmployeeStructures(7L));
        assertThrows(AccessDeniedException.class, settings::getPolicyHistory);
        PayslipDeliveryController delivery = context.getBean(PayslipDeliveryController.class);
        assertThrows(AccessDeniedException.class, () -> delivery.send(12L, 44L, employee));
        assertThrows(AccessDeniedException.class, () -> delivery.download(12L, 44L));
        verifyNoInteractions(context.getBean(PayslipEmailService.class), context.getBean(PayslipPdfService.class));
        verifyNoInteractions(runService, salaryService, context.getBean(PayrollPolicyService.class));
    }

    @Test
    void authorizedRolesCanOnlyUseTheirRespectiveEndpoints() {
        PayrollRunController runs = context.getBean(PayrollRunController.class);
        SalaryStructureController salaries = context.getBean(SalaryStructureController.class);
        Authentication admin = authenticate("admin", "ROLE_ADMIN");
        runs.deleteDraftRun(12L, admin);
        salaries.getEmployeeStructures(7L);
        assertThrows(AccessDeniedException.class, () -> runs.getMyPayslips(admin));
        verify(runService).deleteDraftRun(12L, "admin");
        context.getBean(PayslipDeliveryController.class).send(12L, 44L, admin);
        verify(context.getBean(PayslipEmailService.class)).send(12L, 44L, "admin");
        verify(salaryService).getEmployeeStructures(7L);

        Authentication employee = authenticate("employee", "ROLE_EMPLOYEE");
        runs.getMyPayslips(employee);
        salaries.getMyCurrentStructure(employee);
        verify(runService).getMyPayslips("employee");
        verify(salaryService).getMyCurrentStructure("employee");
    }

    @Test
    void anonymousCannotSendOrDownloadPayslips() {
        SecurityContextHolder.clearContext();
        PayslipDeliveryController delivery = context.getBean(PayslipDeliveryController.class);
        assertThrows(org.springframework.security.authentication.AuthenticationCredentialsNotFoundException.class,
                () -> delivery.download(12L, 44L));
        verifyNoInteractions(runService, context.getBean(PayslipEmailService.class));
    }

    private Authentication authenticate(String username, String role) {
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                username, "unused", List.of(new SimpleGrantedAuthority(role)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return authentication;
    }

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityConfiguration {
        @Bean PayrollRunService payrollRunService() { return mock(PayrollRunService.class); }
        @Bean SalaryStructureService salaryStructureService() { return mock(SalaryStructureService.class); }
        @Bean EmployerProfileService employerProfileService() { return mock(EmployerProfileService.class); }
        @Bean PayrollPolicyService payrollPolicyService() { return mock(PayrollPolicyService.class); }
        @Bean PayslipEmailService payslipEmailService() { return mock(PayslipEmailService.class); }
        @Bean PayslipPdfService payslipPdfService() { return mock(PayslipPdfService.class); }
        @Bean PayslipDeliveryController payslipDeliveryController(
                PayrollRunService payroll, PayslipPdfService pdf, PayslipEmailService email) {
            return new PayslipDeliveryController(payroll, pdf, email);
        }
        @Bean PayrollRunController payrollRunController(PayrollRunService service) {
            return new PayrollRunController(service);
        }
        @Bean SalaryStructureController salaryStructureController(SalaryStructureService service) {
            return new SalaryStructureController(service);
        }
        @Bean PayrollConfigurationController payrollConfigurationController(
                EmployerProfileService profileService, PayrollPolicyService policyService) {
            return new PayrollConfigurationController(profileService, policyService);
        }
    }
}
