package com.force.employee_management.payroll.dto;

public record PayslipEmployerSnapshot(
        String companyName,
        String companyLogoUrl,
        String registeredAddress,
        String city,
        String state,
        String pinCode,
        String contactEmail,
        String contactPhone,
        String tan,
        String pan,
        String gstin,
        String cin,
        String pfEstablishmentCode
) {
}
