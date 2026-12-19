package ua.sumdu.staff.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.model.EmployeeFilter;
import ua.sumdu.staff.model.EmployeeFilter.SortOrder;
import ua.sumdu.staff.util.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeServiceTest {
    private InMemoryEmployeeDao dao;
    private EmployeeService service;
    private final Department it = new Department(1, "IT", null);
    private final Department hr = new Department(2, "HR", null);

    @BeforeEach
    void setUp() {
        dao = new InMemoryEmployeeDao();
        service = new EmployeeService(dao);
        service.save(emp("Андрій", "Шевченко", "30000", 1));
        service.save(emp("Олена", "Коваленко", "45000", 1));
        service.save(emp("Андріана", "Мельник", "20000", 2));
    }

    private static Employee emp(String first, String last, String salary, int dept) {
        return new Employee(null, first, last, null, null, "Інженер",
                LocalDate.of(2020, 1, 1), new BigDecimal(salary), dept);
    }

    @Test
    void searchByNameFragmentIsCaseInsensitive() {
        List<Employee> r = service.search(new EmployeeFilter("андрі", null, null, null, SortOrder.NONE));
        assertEquals(2, r.size());
    }

    @Test
    void filtersBySalaryRangeAndSortsDescending() {
        List<Employee> r = service.search(new EmployeeFilter(null, new BigDecimal("25000"),
                new BigDecimal("50000"), null, SortOrder.DESC));
        assertEquals(List.of("Олена", "Андрій"), r.stream().map(Employee::getFirstName).toList());
    }

    @Test
    void rejectsInvertedSalaryRange() {
        assertThrows(ValidationException.class, () -> service.search(
                new EmployeeFilter(null, new BigDecimal("50000"), new BigDecimal("1000"), null, SortOrder.NONE)));
    }

    @Test
    void transferMovesEmployeeToAnotherDepartment() {
        Employee e = dao.findById(1).orElseThrow();
        e.setDepartmentName("IT");
        service.transfer(e, hr);
        assertEquals(2, dao.findById(1).orElseThrow().getDepartmentId());
        assertEquals("HR", e.getDepartmentName());
    }

    @Test
    void transferToSameDepartmentIsRejected() {
        Employee e = dao.findById(1).orElseThrow();
        assertThrows(ValidationException.class, () -> service.transfer(e, it));
    }

    @Test
    void payrollSumsSalariesOfDepartment() {
        assertEquals(new BigDecimal("75000.00"), service.payroll(it).totalFund());
        assertEquals(2, service.payroll(it).employeeCount());
    }

    @Test
    void saveValidatesInput() {
        Employee bad = emp("Іван", "Петров", "1000", 1);
        bad.setSalary(new BigDecimal("-5"));
        assertThrows(ValidationException.class, () -> service.save(bad));
        Employee noName = emp(" ", "Петров", "1000", 1);
        assertThrows(ValidationException.class, () -> service.save(noName));
    }
}
