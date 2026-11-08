package com.force.employee_management.common.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DepartmentConverterTest {

    private final DepartmentConverter converter = new DepartmentConverter();

    @Test
    void acceptsDepartmentLabelsAndEnumNames() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();

        assertEquals(Department.CONSTRUCTION,
                objectMapper.readValue("\"Constructions\"", Department.class));
        assertEquals(Department.CONSTRUCTION,
                objectMapper.readValue("\"Construction\"", Department.class));
        assertEquals(Department.IT,
                objectMapper.readValue("\"it\"", Department.class));
        assertEquals(Department.HR,
                objectMapper.readValue("\"HR\"", Department.class));
    }

    @Test
    void storesLabelsAndMapsUnknownLegacyValuesToOther() {
        assertEquals("Finance", converter.convertToDatabaseColumn(Department.FINANCE));
        assertEquals(Department.CONSTRUCTION, converter.convertToEntityAttribute("Constructions"));
        assertEquals("Construction", converter.convertToDatabaseColumn(Department.CONSTRUCTION));
        assertEquals(Department.OTHER, converter.convertToEntityAttribute("Legacy Department"));
    }
}
