package com.force.employee_management.common.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum Department {
    CONSTRUCTION("Construction"),
    HR("HR"),
    FINANCE("Finance"),
    OPERATIONS("Operations"),
    IT("IT"),
    OTHER("Other");

    private final String label;

    Department(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    @JsonCreator
    public static Department fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("CONSTRUCTIONS".equals(normalized)) {
            normalized = "CONSTRUCTION";
        }

        for (Department department : values()) {
            if (department.name().equals(normalized)
                    || department.label.toUpperCase(Locale.ROOT).equals(normalized)) {
                return department;
            }
        }

        throw new IllegalArgumentException("Unsupported department: " + value);
    }
}
