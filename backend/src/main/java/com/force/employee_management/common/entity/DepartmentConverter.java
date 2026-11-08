package com.force.employee_management.common.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.logging.Logger;

@Converter
public class DepartmentConverter implements AttributeConverter<Department, String> {

    private static final Logger LOGGER =
            Logger.getLogger(DepartmentConverter.class.getName());

    @Override
    public String convertToDatabaseColumn(Department department) {
        return department == null ? null : department.getLabel();
    }

    @Override
    public Department convertToEntityAttribute(String value) {
        if (value == null) {
            return null;
        }

        try {
            return Department.fromValue(value);
        } catch (IllegalArgumentException ex) {
            LOGGER.warning(
                    "Unrecognized stored department '" + value
                            + "'; mapping it to OTHER. Update the employee record to normalize it."
            );
            return Department.OTHER;
        }
    }
}
