package ua.sumdu.staff.dao;

import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.model.EmployeeFilter;
import ua.sumdu.staff.model.PayrollSummary;
import ua.sumdu.staff.util.DataAccessException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcEmployeeDao implements EmployeeDao {
    private static final String BASE_SELECT = """
            SELECT e.employee_id, e.first_name, e.last_name, e.email, e.phone, e.position,
                   e.hire_date, e.salary, e.department_id, d.department_name
              FROM employees e
              JOIN departments d ON d.department_id = e.department_id
            """;
    private static final String INSERT = """
            INSERT INTO employees (first_name, last_name, email, phone, position, hire_date, salary, department_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String UPDATE = """
            UPDATE employees
               SET first_name = ?, last_name = ?, email = ?, phone = ?, position = ?,
                   hire_date = ?, salary = ?, department_id = ?
             WHERE employee_id = ?
            """;
    private static final String DELETE = "DELETE FROM employees WHERE employee_id = ?";
    private static final String UPDATE_DEPARTMENT =
            "UPDATE employees SET department_id = ? WHERE employee_id = ?";
    private static final String PAYROLL = """
            SELECT d.department_id, d.department_name,
                   COUNT(e.employee_id)          AS cnt,
                   COALESCE(SUM(e.salary), 0)    AS total,
                   COALESCE(AVG(e.salary), 0)    AS avg_salary,
                   COALESCE(MIN(e.salary), 0)    AS min_salary,
                   COALESCE(MAX(e.salary), 0)    AS max_salary
              FROM departments d
              LEFT JOIN employees e ON e.department_id = d.department_id
            """;
    private static final String PAYROLL_GROUP = " GROUP BY d.department_id, d.department_name";

    private final ConnectionProvider connections;

    public JdbcEmployeeDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public List<Employee> findAll() {
        return findByFilter(EmployeeFilter.empty());
    }

    @Override
    public Optional<Employee> findById(Integer id) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE_SELECT + " WHERE e.employee_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.from("Пошук працівника", e);
        }
    }

    @Override
    public List<Employee> findByFilter(EmployeeFilter f) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (f.nameQuery() != null && !f.nameQuery().isBlank()) {
            sql.append(" AND e.first_name ILIKE ?");
            params.add("%" + escapeLike(f.nameQuery().trim()) + "%");
        }
        if (f.minSalary() != null) {
            sql.append(" AND e.salary >= ?");
            params.add(f.minSalary());
        }
        if (f.maxSalary() != null) {
            sql.append(" AND e.salary <= ?");
            params.add(f.maxSalary());
        }
        if (f.departmentId() != null) {
            sql.append(" AND e.department_id = ?");
            params.add(f.departmentId());
        }
        sql.append(switch (f.salarySort()) {
            case ASC -> " ORDER BY e.salary ASC, e.last_name, e.first_name";
            case DESC -> " ORDER BY e.salary DESC, e.last_name, e.first_name";
            case NONE -> " ORDER BY e.last_name, e.first_name";
        });

        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Employee> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw DataAccessException.from("Завантаження працівників", e);
        }
    }

    @Override
    public Integer insert(Employee e) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(ps, e);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                int id = keys.getInt(1);
                e.setId(id);
                return id;
            }
        } catch (SQLException ex) {
            throw DataAccessException.from("Додавання працівника", ex);
        }
    }

    @Override
    public boolean update(Employee e) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(UPDATE)) {
            bindFields(ps, e);
            ps.setInt(9, e.getId());
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw DataAccessException.from("Редагування працівника", ex);
        }
    }

    @Override
    public boolean delete(Integer id) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw DataAccessException.from("Видалення працівника", e);
        }
    }

    @Override
    public boolean updateDepartment(int employeeId, int newDepartmentId) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(UPDATE_DEPARTMENT)) {
            ps.setInt(1, newDepartmentId);
            ps.setInt(2, employeeId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw DataAccessException.from("Переведення працівника", e);
        }
    }

    @Override
    public Optional<PayrollSummary> payrollByDepartment(int departmentId) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(PAYROLL + " WHERE d.department_id = ?" + PAYROLL_GROUP)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPayroll(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.from("Розрахунок фонду заробітної плати", e);
        }
    }

    @Override
    public List<PayrollSummary> payrollForAllDepartments() {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(PAYROLL + PAYROLL_GROUP + " ORDER BY total DESC");
             ResultSet rs = ps.executeQuery()) {
            List<PayrollSummary> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapPayroll(rs));
            }
            return result;
        } catch (SQLException e) {
            throw DataAccessException.from("Розрахунок фонду заробітної плати", e);
        }
    }

    private static void bindFields(PreparedStatement ps, Employee e) throws SQLException {
        ps.setString(1, e.getFirstName());
        ps.setString(2, e.getLastName());
        ps.setString(3, e.getEmail());
        ps.setString(4, e.getPhone());
        ps.setString(5, e.getPosition());
        ps.setDate(6, Date.valueOf(e.getHireDate()));
        ps.setBigDecimal(7, e.getSalary());
        ps.setInt(8, e.getDepartmentId());
    }

    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    static Employee map(ResultSet rs) throws SQLException {
        Employee e = new Employee(
                rs.getInt("employee_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("position"),
                rs.getDate("hire_date").toLocalDate(),
                rs.getBigDecimal("salary"),
                rs.getInt("department_id"));
        e.setDepartmentName(rs.getString("department_name"));
        return e;
    }

    private static PayrollSummary mapPayroll(ResultSet rs) throws SQLException {
        return new PayrollSummary(
                rs.getInt("department_id"),
                rs.getString("department_name"),
                rs.getInt("cnt"),
                scale(rs.getBigDecimal("total")),
                scale(rs.getBigDecimal("avg_salary")),
                scale(rs.getBigDecimal("min_salary")),
                scale(rs.getBigDecimal("max_salary")));
    }

    private static BigDecimal scale(BigDecimal v) {
        return v.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
