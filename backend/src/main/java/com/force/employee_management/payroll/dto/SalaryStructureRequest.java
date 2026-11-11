package com.force.employee_management.payroll.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public class SalaryStructureRequest {

    @NotNull
    private LocalDate effectiveFrom;

    @NotNull
    private Map<String, BigDecimal> components;

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public Map<String, BigDecimal> getComponents() {
        return components;
    }

    public void setComponents(Map<String, BigDecimal> components) {
        this.components = components;
    }
}
