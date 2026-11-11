package com.force.employee_management.payroll.entity;

public enum SalaryComponentCode {
    BASIC("Basic pay", SalaryComponentCategory.FIXED_EARNING),
    DEARNESS_ALLOWANCE("Dearness allowance", SalaryComponentCategory.FIXED_EARNING),
    HRA("House rent allowance", SalaryComponentCategory.FIXED_EARNING),
    SPECIAL_ALLOWANCE("Special allowance", SalaryComponentCategory.FIXED_EARNING),
    CONVEYANCE_ALLOWANCE("Conveyance allowance", SalaryComponentCategory.FIXED_EARNING),
    MEDICAL_ALLOWANCE("Medical allowance", SalaryComponentCategory.FIXED_EARNING),
    LTA("Leave travel allowance", SalaryComponentCategory.FIXED_EARNING),
    SITE_ALLOWANCE("Site allowance", SalaryComponentCategory.FIXED_EARNING),
    OTHER_FIXED_ALLOWANCE("Other fixed allowance", SalaryComponentCategory.FIXED_EARNING),
    ATTENDANCE_INCENTIVE("Attendance incentive", SalaryComponentCategory.VARIABLE_EARNING),
    PERFORMANCE_BONUS("Performance bonus", SalaryComponentCategory.VARIABLE_EARNING),
    OVERTIME_PAY("Overtime pay", SalaryComponentCategory.VARIABLE_EARNING),
    ARREARS("Arrears", SalaryComponentCategory.VARIABLE_EARNING),
    OTHER_VARIABLE_EARNING("Other variable earning", SalaryComponentCategory.VARIABLE_EARNING),
    EMPLOYEE_PF("Employee provident fund", SalaryComponentCategory.EMPLOYEE_DEDUCTION),
    VPF("Voluntary provident fund", SalaryComponentCategory.EMPLOYEE_DEDUCTION),
    EMPLOYEE_ESI("Employee ESI", SalaryComponentCategory.EMPLOYEE_DEDUCTION),
    PROFESSIONAL_TAX("Professional tax", SalaryComponentCategory.EMPLOYEE_DEDUCTION),
    TDS("Income tax / TDS", SalaryComponentCategory.EMPLOYEE_DEDUCTION),
    LOAN_RECOVERY("Loan / salary advance recovery", SalaryComponentCategory.EMPLOYEE_DEDUCTION),
    OTHER_DEDUCTION("Other deduction", SalaryComponentCategory.EMPLOYEE_DEDUCTION),
    EMPLOYER_PF("Employer provident fund", SalaryComponentCategory.EMPLOYER_CONTRIBUTION),
    EMPLOYER_ESI("Employer ESI", SalaryComponentCategory.EMPLOYER_CONTRIBUTION);

    private final String label;
    private final SalaryComponentCategory category;

    SalaryComponentCode(String label, SalaryComponentCategory category) {
        this.label = label;
        this.category = category;
    }

    public String getLabel() {
        return label;
    }

    public SalaryComponentCategory getCategory() {
        return category;
    }
}
