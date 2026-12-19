package ua.sumdu.staff.model;

import java.math.BigDecimal;

public record EmployeeFilter(
        String nameQuery,
        BigDecimal minSalary,
        BigDecimal maxSalary,
        Integer departmentId,
        SortOrder salarySort) {
    public enum SortOrder {
        NONE("Без сортування"),
        ASC("За зростанням ЗП"),
        DESC("За спаданням ЗП");

        private final String title;

        SortOrder(String title) { this.title = title; }

        @Override
        public String toString() { return title; }
    }

    public static EmployeeFilter empty() {
        return new EmployeeFilter(null, null, null, null, SortOrder.NONE);
    }

    public SortOrder salarySort() {
        return salarySort == null ? SortOrder.NONE : salarySort;
    }
}
