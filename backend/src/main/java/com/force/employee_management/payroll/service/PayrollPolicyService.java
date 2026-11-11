package com.force.employee_management.payroll.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.payroll.dto.PayrollConfigurationStatus;
import com.force.employee_management.payroll.dto.PayrollDeductionRuleRequest;
import com.force.employee_management.payroll.dto.PayrollDeductionRuleResponse;
import com.force.employee_management.payroll.dto.PayrollPolicyRequest;
import com.force.employee_management.payroll.dto.PayrollPolicyResponse;
import com.force.employee_management.payroll.entity.ComponentTaxTreatment;
import com.force.employee_management.payroll.entity.EmployerProfile;
import com.force.employee_management.payroll.entity.PayrollComponentCode;
import com.force.employee_management.payroll.entity.PayrollDeductionCode;
import com.force.employee_management.payroll.entity.PayrollDeductionRule;
import com.force.employee_management.payroll.entity.PayrollPayDateRule;
import com.force.employee_management.payroll.entity.PayrollPayFrequency;
import com.force.employee_management.payroll.entity.PayrollPolicy;
import com.force.employee_management.payroll.entity.PayrollRuleBasis;
import com.force.employee_management.payroll.repository.EmployerProfileRepository;
import com.force.employee_management.payroll.repository.PayrollPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PayrollPolicyService {

    private final PayrollPolicyRepository policyRepository;
    private final EmployerProfileRepository employerProfileRepository;
    private final AuditLogService auditLogService;

    public PayrollPolicyService(
            PayrollPolicyRepository policyRepository,
            EmployerProfileRepository employerProfileRepository,
            AuditLogService auditLogService
    ) {
        this.policyRepository = policyRepository;
        this.employerProfileRepository = employerProfileRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<PayrollPolicyResponse> getPolicyHistory() {
        return policyRepository.findAllByOrderByEffectiveFromDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PayrollPolicyResponse createPolicyVersion(PayrollPolicyRequest request, String actorUsername) {
        employerProfileRepository.findByIdForUpdate(EmployerProfile.SINGLETON_ID)
                .orElseThrow(() -> new BusinessException(
                        "Save the employer profile before configuring a payroll policy"
                ));
        if (!request.isPayrollOwnerConfirmed()) {
            throw new BusinessException("Payroll owner confirmation is required");
        }
        if (request.getPayDateRule() == PayrollPayDateRule.DAY_OF_MONTH
                && request.getPayDayOfMonth() == null) {
            throw new BusinessException("Pay day of month is required for this pay date rule");
        }
        if (request.getPayDateRule() != PayrollPayDateRule.DAY_OF_MONTH
                && request.getPayDayOfMonth() != null) {
            throw new BusinessException("Pay day of month must be empty for the selected pay date rule");
        }
        if (request.getPayFrequency() != PayrollPayFrequency.MONTHLY
                && request.getPayDateRule() != PayrollPayDateRule.PAY_PERIOD_END) {
            throw new BusinessException("Non-monthly schedules must use the pay period end date rule");
        }

        LocalDate effectiveFrom = request.getEffectiveFrom();
        List<PayrollPolicy> existing = policyRepository.findAllByOrderByEffectiveFromDesc();
        for (PayrollPolicy oldPolicy : existing) {
            if (oldPolicy.getEffectiveFrom().isBefore(effectiveFrom)
                    && (oldPolicy.getEffectiveTo() == null
                    || !oldPolicy.getEffectiveTo().isBefore(effectiveFrom))) {
                oldPolicy.setEffectiveTo(effectiveFrom.minusDays(1));
            } else if (!oldPolicy.getEffectiveFrom().isBefore(effectiveFrom)) {
                throw new BusinessException(
                        "A policy version already starts on or after this date; choose a later date"
                );
            }
        }

        Map<PayrollComponentCode, ComponentTaxTreatment> treatments =
                buildComponentTreatments(request.getComponentTreatments());
        Map<PayrollComponentCode, Boolean> proration =
                buildComponentProration(request.getComponentProration());
        Map<PayrollDeductionCode, PayrollDeductionRule> rules =
                buildDeductionRules(request.getDeductionRules());

        PayrollPolicy policy = new PayrollPolicy();
        policy.setEffectiveFrom(effectiveFrom);
        policy.setPayFrequency(request.getPayFrequency());
        policy.setPayDateRule(request.getPayDateRule());
        policy.setPayDayOfMonth(request.getPayDayOfMonth());
        policy.setCurrency(request.getCurrency().trim().toUpperCase(Locale.ROOT));
        policy.setProrationBasis(request.getProrationBasis());
        policy.setRoundingMode(request.getRoundingMode());
        policy.setLopProrationEnabled(request.isLopProrationEnabled());
        policy.setPayrollOwnerConfirmed(true);
        policy.setCreatedBy(actorUsername);
        policy.setComponentTreatments(treatments);
        policy.setComponentProration(proration);
        policy.setDeductionRules(rules);

        PayrollPolicy saved = policyRepository.save(policy);
        auditLogService.record(
                actorUsername,
                AuditEntityType.PAYROLL_POLICY,
                saved.getId(),
                "PAYROLL_POLICY_CREATED",
                Map.of(
                        "effectiveFrom", effectiveFrom.toString(),
                        "enabledRules", rules.entrySet().stream()
                                .filter(entry -> entry.getValue().isEnabled())
                                .map(entry -> entry.getKey().name())
                                .toList(),
                        "configuredComponentTreatments", treatments.entrySet().stream()
                                .filter(entry -> entry.getValue() != ComponentTaxTreatment.NOT_CONFIGURED)
                                .map(entry -> entry.getKey().name())
                                .toList()
                )
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PayrollConfigurationStatus getConfigurationStatus() {
        List<String> missingEmployerFields = missingEmployerFields();
        List<PayrollPolicy> policies = policyRepository.findAllByOrderByEffectiveFromDesc();
        LocalDate today = LocalDate.now();
        PayrollPolicy current = policies.stream()
                .filter(policy -> !policy.getEffectiveFrom().isAfter(today))
                .filter(policy -> policy.getEffectiveTo() == null || !policy.getEffectiveTo().isBefore(today))
                .findFirst()
                .orElse(null);
        String policyState;
        if (current != null) {
            policyState = current.isPayrollOwnerConfirmed() ? "ACTIVE" : "NOT_CONFIRMED";
        } else if (policies.isEmpty()) {
            policyState = "MISSING";
        } else if (policies.getFirst().getEffectiveFrom().isAfter(today)) {
            policyState = "SCHEDULED";
        } else {
            policyState = "EXPIRED";
        }

        List<String> unconfiguredTreatments = current == null
                ? List.of()
                : Arrays.stream(PayrollComponentCode.values())
                .filter(code -> current.getComponentTreatments().getOrDefault(
                        code,
                        ComponentTaxTreatment.NOT_CONFIGURED
                ) == ComponentTaxTreatment.NOT_CONFIGURED)
                .map(Enum::name)
                .toList();
        List<String> incompleteRules = current == null
                ? List.of()
                : current.getDeductionRules().entrySet().stream()
                .filter(entry -> entry.getValue().isEnabled()
                        && !hasValidRuleConfiguration(entry.getValue()))
                .map(entry -> entry.getKey().name())
                .toList();

        boolean profileConfigured = missingEmployerFields.isEmpty();
        boolean hasCurrentPolicy = current != null;
        boolean confirmed = current != null && current.isPayrollOwnerConfirmed();
        boolean ready = profileConfigured && confirmed
                && unconfiguredTreatments.isEmpty()
                && incompleteRules.isEmpty();
        return new PayrollConfigurationStatus(
                profileConfigured,
                policyState,
                hasCurrentPolicy,
                confirmed,
                ready,
                current == null ? null : current.getEffectiveFrom(),
                missingEmployerFields,
                unconfiguredTreatments,
                incompleteRules
        );
    }

    private List<String> missingEmployerFields() {
        return employerProfileRepository.findById(EmployerProfile.SINGLETON_ID)
                .map(profile -> {
                    List<String> missing = new ArrayList<>();
                    if (blank(profile.getCompanyName())) missing.add("companyName");
                    if (blank(profile.getRegisteredAddress())) missing.add("registeredAddress");
                    if (blank(profile.getCity())) missing.add("city");
                    if (blank(profile.getState())) missing.add("state");
                    if (blank(profile.getPinCode())) missing.add("pinCode");
                    return missing;
                })
                .orElse(List.of("employerProfile"));
    }

    private Map<PayrollComponentCode, ComponentTaxTreatment> buildComponentTreatments(
            Map<String, ComponentTaxTreatment> requested
    ) {
        Map<PayrollComponentCode, ComponentTaxTreatment> treatments =
                new EnumMap<>(PayrollComponentCode.class);
        for (PayrollComponentCode code : PayrollComponentCode.values()) {
            treatments.put(code, ComponentTaxTreatment.NOT_CONFIGURED);
        }
        if (requested == null) return treatments;

        requested.forEach((key, treatment) -> {
            PayrollComponentCode code = parseCode(key, PayrollComponentCode.class);
            if (treatment == null) {
                throw new BusinessException("Component treatment is required for " + key);
            }
            treatments.put(code, treatment);
        });
        return treatments;
    }

    private Map<PayrollDeductionCode, PayrollDeductionRule> buildDeductionRules(
            Map<String, PayrollDeductionRuleRequest> requested
    ) {
        Map<PayrollDeductionCode, PayrollDeductionRule> rules =
                new EnumMap<>(PayrollDeductionCode.class);
        for (PayrollDeductionCode code : PayrollDeductionCode.values()) {
            rules.put(code, emptyRule());
        }
        if (requested == null) return rules;

        requested.forEach((key, request) -> {
            PayrollDeductionCode code = parseCode(key, PayrollDeductionCode.class);
            if (request == null) {
                throw new BusinessException("Deduction rule is required for " + key);
            }
            PayrollDeductionRule rule = toRule(request, key);
            rules.put(code, rule);
        });
        return rules;
    }

    private Map<PayrollComponentCode, Boolean> buildComponentProration(Map<String, Boolean> requested) {
        Map<PayrollComponentCode, Boolean> proration = new EnumMap<>(PayrollComponentCode.class);
        for (PayrollComponentCode code : PayrollComponentCode.values()) {
            proration.put(code, false);
        }
        if (requested == null) return proration;
        requested.forEach((key, enabled) -> {
            PayrollComponentCode code = parseCode(key, PayrollComponentCode.class);
            if (enabled == null) {
                throw new BusinessException("Proration setting is required for " + key);
            }
            proration.put(code, enabled);
        });
        return proration;
    }

    private PayrollDeductionRule toRule(PayrollDeductionRuleRequest request, String code) {
        BigDecimal rate = valueOrZero(request.getRatePercent());
        BigDecimal threshold = valueOrZero(request.getThresholdAmount());
        BigDecimal fixed = valueOrZero(request.getFixedAmount());
        BigDecimal cap = valueOrZero(request.getCapAmount());
        validateMoney(threshold, code + " threshold");
        validateMoney(fixed, code + " fixed amount");
        validateMoney(cap, code + " cap");
        if (rate.signum() < 0 || rate.compareTo(new BigDecimal("100")) > 0
                || rate.scale() > 4 || rate.precision() > 7) {
            throw new BusinessException(code + " rate must be between 0 and 100 with at most 4 decimals");
        }
        if (request.isEnabled()) {
            PayrollRuleBasis basis = request.getBasis();
            if (basis == null) throw new BusinessException(code + " requires a calculation basis");
            if (basis == PayrollRuleBasis.FIXED_AMOUNT && fixed.signum() <= 0) {
                throw new BusinessException(code + " requires a positive fixed amount");
            }
            if (basis != PayrollRuleBasis.FIXED_AMOUNT && rate.signum() <= 0) {
                throw new BusinessException(code + " requires a positive percentage rate");
            }
        }

        PayrollDeductionRule rule = new PayrollDeductionRule();
        rule.setEnabled(request.isEnabled());
        rule.setBasis(request.getBasis());
        rule.setRatePercent(rate);
        rule.setThresholdAmount(threshold);
        rule.setFixedAmount(fixed);
        rule.setCapAmount(cap);
        return rule;
    }

    private void validateMoney(BigDecimal value, String label) {
        if (value.signum() < 0 || value.scale() > 2 || value.precision() > 14) {
            throw new BusinessException(label + " must be non-negative with at most 12 digits and 2 decimals");
        }
    }

    private boolean hasValidRuleConfiguration(PayrollDeductionRule rule) {
        return rule.getBasis() != null
                && (rule.getBasis() == PayrollRuleBasis.FIXED_AMOUNT
                ? rule.getFixedAmount().signum() > 0
                : rule.getRatePercent().signum() > 0);
    }

    private <T extends Enum<T>> T parseCode(String value, Class<T> codeType) {
        try {
            return Enum.valueOf(codeType, value);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new BusinessException("Unknown payroll code: " + value);
        }
    }

    private PayrollDeductionRule emptyRule() {
        PayrollDeductionRule rule = new PayrollDeductionRule();
        rule.setEnabled(false);
        rule.setBasis(null);
        rule.setRatePercent(BigDecimal.ZERO.setScale(4));
        rule.setThresholdAmount(BigDecimal.ZERO.setScale(2));
        rule.setFixedAmount(BigDecimal.ZERO.setScale(2));
        rule.setCapAmount(BigDecimal.ZERO.setScale(2));
        return rule;
    }

    private BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private PayrollPolicyResponse toResponse(PayrollPolicy policy) {
        Map<String, ComponentTaxTreatment> treatments = new LinkedHashMap<>();
        for (PayrollComponentCode code : PayrollComponentCode.values()) {
            treatments.put(
                    code.name(),
                    policy.getComponentTreatments().getOrDefault(code, ComponentTaxTreatment.NOT_CONFIGURED)
            );
        }
        Map<String, PayrollDeductionRuleResponse> rules = new LinkedHashMap<>();
        for (PayrollDeductionCode code : PayrollDeductionCode.values()) {
            PayrollDeductionRule rule = policy.getDeductionRules().getOrDefault(code, emptyRule());
            rules.put(code.name(), new PayrollDeductionRuleResponse(
                    rule.isEnabled(),
                    rule.getBasis(),
                    rule.getRatePercent(),
                    rule.getThresholdAmount(),
                    rule.getFixedAmount(),
                    rule.getCapAmount()
            ));
        }
        Map<String, Boolean> proration = new LinkedHashMap<>();
        for (PayrollComponentCode code : PayrollComponentCode.values()) {
            proration.put(code.name(), policy.getComponentProration().getOrDefault(code, false));
        }
        return new PayrollPolicyResponse(
                policy.getId(),
                policy.getEffectiveFrom(),
                policy.getEffectiveTo(),
                policy.getPayFrequency(),
                policy.getPayDateRule(),
                policy.getPayDayOfMonth(),
                policy.getCurrency(),
                policy.getProrationBasis(),
                policy.getRoundingMode(),
                policy.isLopProrationEnabled(),
                policy.isPayrollOwnerConfirmed(),
                treatments,
                proration,
                rules
        );
    }
}
