package com.force.employee_management.payroll.entity;

import com.force.employee_management.employee.entity.Employee;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

@Entity
@Table(
        name = "salary_structures",
        indexes = {
                @Index(name = "idx_salary_structure_employee_effective", columnList = "employee_id,effective_from")
        }
)
public class SalaryStructure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ElementCollection
    @CollectionTable(
            name = "salary_structure_components",
            joinColumns = @JoinColumn(name = "salary_structure_id")
    )
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "component_code", length = 40)
    @Column(name = "amount", nullable = false, precision = 14, scale = 2)
    private Map<SalaryComponentCode, BigDecimal> components = new EnumMap<>(SalaryComponentCode.class);

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public LocalDate getEffectiveTo() {
        return effectiveTo;
    }

    public void setEffectiveTo(LocalDate effectiveTo) {
        this.effectiveTo = effectiveTo;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public long getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Map<SalaryComponentCode, BigDecimal> getComponents() {
        return components;
    }

    public void setComponents(Map<SalaryComponentCode, BigDecimal> components) {
        this.components = new EnumMap<>(components);
    }
}
