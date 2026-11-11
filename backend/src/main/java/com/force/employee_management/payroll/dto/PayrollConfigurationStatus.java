package com.force.employee_management.payroll.dto;

import java.time.LocalDate;
import java.util.List;

public record PayrollConfigurationStatus(
        boolean employerProfileConfigured,
        String policyState,
        boolean hasCurrentPolicy,
        boolean payrollOwnerConfirmed,
        boolean readyForPayrollPreview,
        LocalDate currentPolicyEffectiveFrom,
        List<String> missingEmployerFields,
        List<String> unconfiguredComponentTreatments,
        List<String> enabledRulesMissingConfiguration
) {
}
