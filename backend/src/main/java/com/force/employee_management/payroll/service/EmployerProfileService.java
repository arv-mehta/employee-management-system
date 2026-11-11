package com.force.employee_management.payroll.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.payroll.dto.EmployerProfileRequest;
import com.force.employee_management.payroll.dto.EmployerProfileResponse;
import com.force.employee_management.payroll.entity.EmployerProfile;
import com.force.employee_management.payroll.repository.EmployerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class EmployerProfileService {

    private final EmployerProfileRepository repository;
    private final AuditLogService auditLogService;

    public EmployerProfileService(
            EmployerProfileRepository repository,
            AuditLogService auditLogService
    ) {
        this.repository = repository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public EmployerProfileResponse getMaskedProfile() {
        EmployerProfile profile = repository.findById(EmployerProfile.SINGLETON_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Employer profile is not configured"));
        return toResponse(profile, false);
    }

    @Transactional(readOnly = true)
    public EmployerProfileResponse getProfileForEdit() {
        EmployerProfile profile = repository.findById(EmployerProfile.SINGLETON_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Employer profile is not configured"));
        return toResponse(profile, true);
    }

    @Transactional
    public EmployerProfileResponse saveProfile(EmployerProfileRequest request, String actorUsername) {
        EmployerProfile profile = repository.findById(EmployerProfile.SINGLETON_ID)
                .orElseGet(EmployerProfile::new);
        boolean isNew = !repository.existsById(EmployerProfile.SINGLETON_ID);
        List<String> changedFields = changedFields(profile, request);

        profile.setCompanyName(clean(request.getCompanyName()));
        profile.setCompanyLogoUrl(clean(request.getCompanyLogoUrl()));
        profile.setRegisteredAddress(clean(request.getRegisteredAddress()));
        profile.setCity(clean(request.getCity()));
        profile.setState(clean(request.getState()));
        profile.setPinCode(clean(request.getPinCode()));
        profile.setContactEmail(clean(request.getContactEmail()));
        profile.setContactPhone(clean(request.getContactPhone()));
        profile.setTan(uppercase(request.getTan()));
        profile.setPan(uppercase(request.getPan()));
        profile.setGstin(uppercase(request.getGstin()));
        profile.setCin(uppercase(request.getCin()));
        profile.setPfEstablishmentCode(uppercase(request.getPfEstablishmentCode()));

        EmployerProfile saved = repository.save(profile);
        if (isNew || !changedFields.isEmpty()) {
            auditLogService.record(
                    actorUsername,
                    AuditEntityType.EMPLOYER_PROFILE,
                    saved.getId(),
                    isNew ? "EMPLOYER_PROFILE_CREATED" : "EMPLOYER_PROFILE_UPDATED",
                    Map.of("changedFields", isNew ? List.of(
                            "companyName",
                            "companyLogoUrl",
                            "registeredAddress",
                            "city",
                            "state",
                            "pinCode",
                            "contactEmail",
                            "contactPhone",
                            "tan",
                            "pan",
                            "gstin",
                            "cin",
                            "pfEstablishmentCode"
                    ) : changedFields)
            );
        }
        return toResponse(saved, true);
    }

    private List<String> changedFields(EmployerProfile profile, EmployerProfileRequest request) {
        Map<String, String> before = new LinkedHashMap<>();
        before.put("companyName", profile.getCompanyName());
        before.put("companyLogoUrl", profile.getCompanyLogoUrl());
        before.put("registeredAddress", profile.getRegisteredAddress());
        before.put("city", profile.getCity());
        before.put("state", profile.getState());
        before.put("pinCode", profile.getPinCode());
        before.put("contactEmail", profile.getContactEmail());
        before.put("contactPhone", profile.getContactPhone());
        before.put("tan", profile.getTan());
        before.put("pan", profile.getPan());
        before.put("gstin", profile.getGstin());
        before.put("cin", profile.getCin());
        before.put("pfEstablishmentCode", profile.getPfEstablishmentCode());

        Map<String, String> after = new LinkedHashMap<>();
        after.put("companyName", clean(request.getCompanyName()));
        after.put("companyLogoUrl", clean(request.getCompanyLogoUrl()));
        after.put("registeredAddress", clean(request.getRegisteredAddress()));
        after.put("city", clean(request.getCity()));
        after.put("state", clean(request.getState()));
        after.put("pinCode", clean(request.getPinCode()));
        after.put("contactEmail", clean(request.getContactEmail()));
        after.put("contactPhone", clean(request.getContactPhone()));
        after.put("tan", uppercase(request.getTan()));
        after.put("pan", uppercase(request.getPan()));
        after.put("gstin", uppercase(request.getGstin()));
        after.put("cin", uppercase(request.getCin()));
        after.put("pfEstablishmentCode", uppercase(request.getPfEstablishmentCode()));

        List<String> changed = new ArrayList<>();
        after.forEach((field, value) -> {
            if (!Objects.equals(before.get(field), value)) {
                changed.add(field);
            }
        });
        return changed;
    }

    private EmployerProfileResponse toResponse(EmployerProfile profile, boolean revealIdentifiers) {
        return new EmployerProfileResponse(
                profile.getCompanyName(),
                profile.getCompanyLogoUrl(),
                profile.getRegisteredAddress(),
                profile.getCity(),
                profile.getState(),
                profile.getPinCode(),
                profile.getContactEmail(),
                profile.getContactPhone(),
                revealIdentifiers ? profile.getTan() : mask(profile.getTan()),
                revealIdentifiers ? profile.getPan() : mask(profile.getPan()),
                revealIdentifiers ? profile.getGstin() : mask(profile.getGstin()),
                revealIdentifiers ? profile.getCin() : mask(profile.getCin()),
                revealIdentifiers
                        ? profile.getPfEstablishmentCode()
                        : mask(profile.getPfEstablishmentCode())
        );
    }

    private String mask(String value) {
        if (value == null || value.isBlank()) return value;
        if (value.length() <= 4) return "*".repeat(value.length());
        return "******" + value.substring(Math.max(0, value.length() - 4));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String uppercase(String value) {
        String cleaned = clean(value);
        return cleaned == null ? null : cleaned.toUpperCase(Locale.ROOT);
    }
}
