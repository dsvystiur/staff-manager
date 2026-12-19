package ua.sumdu.staff.model;

import java.math.BigDecimal;

public record PayrollSummary(
        int departmentId,
        String departmentName,
        int employeeCount,
        BigDecimal totalFund,
        BigDecimal averageSalary,
        BigDecimal minSalary,
        BigDecimal maxSalary) {
}
