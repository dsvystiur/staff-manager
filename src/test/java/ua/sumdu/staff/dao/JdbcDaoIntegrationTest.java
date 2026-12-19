package ua.sumdu.staff.dao;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.model.EmployeeFilter;
import ua.sumdu.staff.model.EmployeeFilter.SortOrder;
import ua.sumdu.staff.model.PayrollSummary;
import ua.sumdu.staff.util.DataAccessException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class JdbcDaoIntegrationTest {
    private static final String URL = System.getenv("STAFF_TEST_DB_URL");
    private static final String USER = System.getenv().getOrDefault("STAFF_TEST_DB_USER", "postgres");
    private static final String PASS = System.getenv().getOrDefault("STAFF_TEST_DB_PASSWORD", "");

    private final ConnectionProvider cp = () -> DriverManager.getConnection(URL, USER, PASS);
    private JdbcEmployeeDao employees;
    private JdbcDepartmentDao departments;

    @BeforeAll
    static void requireDb() {
        assumeTrue(URL != null, "STAFF_TEST_DB_URL не задано – інтеграційні тести пропущено");
    }

    @BeforeEach
    void resetDb() throws Exception {
        try (Connection c = cp.getConnection(); Statement st = c.createStatement()) {
            st.execute(Files.readString(Path.of("sql/schema.sql")));
            st.execute(Files.readString(Path.of("sql/data.sql")));
        }
        employees = new JdbcEmployeeDao(cp);
        departments = new JdbcDepartmentDao(cp);
    }

    @Test
    void findsByNameRangeAndSortsBySalary() {
        List<Employee> r = employees.findByFilter(
                new EmployeeFilter("андрій", null, null, null, SortOrder.DESC));
        assertEquals(2, r.size());
        assertTrue(r.get(0).getSalary().compareTo(r.get(1).getSalary()) >= 0);

        r = employees.findByFilter(new EmployeeFilter(null, new BigDecimal("30000"),
                new BigDecimal("45000"), null, SortOrder.ASC));
        assertFalse(r.isEmpty());
        assertTrue(r.stream().allMatch(e -> e.getSalary().compareTo(new BigDecimal("30000")) >= 0
                && e.getSalary().compareTo(new BigDecimal("45000")) <= 0));
        for (int i = 1; i < r.size(); i++) {
            assertTrue(r.get(i - 1).getSalary().compareTo(r.get(i).getSalary()) <= 0);
        }
    }

    @Test
    void likeWildcardsAreEscaped() {
        assertTrue(employees.findByFilter(new EmployeeFilter("%", null, null, null, SortOrder.NONE)).isEmpty());
    }

    @Test
    void crudCycle() {
        Employee e = new Employee(null, "Тест", "Тестенко", "test@company.ua", null, "Стажер",
                LocalDate.of(2024, 5, 1), new BigDecimal("15000.00"), 1);
        int id = employees.insert(e);
        assertEquals("Бухгалтерія", employees.findById(id).orElseThrow().getDepartmentName());
        e.setSalary(new BigDecimal("16000.00"));
        assertTrue(employees.update(e));
        assertEquals(0, new BigDecimal("16000").compareTo(employees.findById(id).orElseThrow().getSalary()));
        assertTrue(employees.delete(id));
        assertTrue(employees.findById(id).isEmpty());
    }

    @Test
    void duplicateEmailGivesReadableError() {
        Employee e = new Employee(null, "Інша", "Олена", "o.kovalenko@company.ua", null, "X",
                LocalDate.of(2024, 5, 1), BigDecimal.TEN, 1);
        DataAccessException ex = assertThrows(DataAccessException.class, () -> employees.insert(e));
        assertTrue(ex.getMessage().contains("e-mail"), ex.getMessage());
    }

    @Test
    void transferAndPayroll() {
        PayrollSummary before = employees.payrollByDepartment(1).orElseThrow();
        assertEquals(3, before.employeeCount());
        assertEquals(0, new BigDecimal("92500").compareTo(before.totalFund()));

        assertTrue(employees.updateDepartment(1, 5));
        assertEquals(2, employees.payrollByDepartment(1).orElseThrow().employeeCount());
        assertEquals(5, employees.findById(1).orElseThrow().getDepartmentId());
    }

    @Test
    void cannotDeleteDepartmentWithEmployees() {
        assertThrows(DataAccessException.class, () -> departments.delete(1));
        Department empty = new Department(null, "Новий", null);
        int id = departments.insert(empty);
        assertEquals(0, departments.countEmployees(id));
        assertTrue(departments.delete(id));
    }

    @Test
    void importIsAtomic() throws SQLException {
        JdbcDataExchangeDao exchange = new JdbcDataExchangeDao(cp);
        Department newDept = new Department(100, "Юридичний відділ", "Суми");
        Employee ok = new Employee(null, "Юрій", "Правник", "lawyer@company.ua", null, "Юрист",
                LocalDate.of(2023, 1, 1), new BigDecimal("40000"), 100);
        Employee dup = new Employee(null, "Копія", "Копієнко", "o.kovalenko@company.ua", null, "X",
                LocalDate.of(2023, 1, 1), BigDecimal.TEN, 100);
        assertThrows(DataAccessException.class, () -> exchange.merge(List.of(newDept), List.of(ok, dup)));
        assertTrue(departments.findById(100).isEmpty(), "транзакцію мало бути відкочено");

        var r = exchange.merge(List.of(newDept), List.of(ok));
        assertEquals(1, r.departmentsInserted());
        assertEquals(1, r.employeesInserted());

        int id = departments.insert(new Department(null, "Ще один", null));
        assertTrue(id > 100);
    }
}
