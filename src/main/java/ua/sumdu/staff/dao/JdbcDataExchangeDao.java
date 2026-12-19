package ua.sumdu.staff.dao;

import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.util.DataAccessException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public class JdbcDataExchangeDao implements DataExchangeDao {
    private static final String DEPT_EXISTS = "SELECT 1 FROM departments WHERE department_id = ?";
    private static final String DEPT_UPDATE =
            "UPDATE departments SET department_name = ?, location = ? WHERE department_id = ?";
    private static final String DEPT_INSERT_WITH_ID =
            "INSERT INTO departments (department_id, department_name, location) VALUES (?, ?, ?)";

    private static final String EMP_EXISTS = "SELECT 1 FROM employees WHERE employee_id = ?";
    private static final String EMP_UPDATE = """
            UPDATE employees SET first_name = ?, last_name = ?, email = ?, phone = ?, position = ?,
                   hire_date = ?, salary = ?, department_id = ?
             WHERE employee_id = ?
            """;
    private static final String EMP_INSERT_WITH_ID = """
            INSERT INTO employees (first_name, last_name, email, phone, position, hire_date, salary,
                                   department_id, employee_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String EMP_INSERT = """
            INSERT INTO employees (first_name, last_name, email, phone, position, hire_date, salary, department_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String SYNC_SEQUENCES = """
            SELECT setval(pg_get_serial_sequence('departments', 'department_id'),
                          COALESCE((SELECT MAX(department_id) FROM departments), 0) + 1, false);
            SELECT setval(pg_get_serial_sequence('employees', 'employee_id'),
                          COALESCE((SELECT MAX(employee_id) FROM employees), 0) + 1, false);
            """;

    private final ConnectionProvider connections;

    public JdbcDataExchangeDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public ImportResult merge(List<Department> departments, List<Employee> employees) {
        try (Connection c = connections.getConnection()) {
            c.setAutoCommit(false);
            try {
                int dIns = 0, dUpd = 0, eIns = 0, eUpd = 0;
                for (Department d : departments) {
                    if (exists(c, DEPT_EXISTS, d.getId())) {
                        try (PreparedStatement ps = c.prepareStatement(DEPT_UPDATE)) {
                            ps.setString(1, d.getName());
                            ps.setString(2, d.getLocation());
                            ps.setInt(3, d.getId());
                            ps.executeUpdate();
                        }
                        dUpd++;
                    } else {
                        try (PreparedStatement ps = c.prepareStatement(DEPT_INSERT_WITH_ID)) {
                            ps.setInt(1, d.getId());
                            ps.setString(2, d.getName());
                            ps.setString(3, d.getLocation());
                            ps.executeUpdate();
                        }
                        dIns++;
                    }
                }
                for (Employee e : employees) {
                    if (e.getId() != null && exists(c, EMP_EXISTS, e.getId())) {
                        try (PreparedStatement ps = c.prepareStatement(EMP_UPDATE)) {
                            bind(ps, e);
                            ps.setInt(9, e.getId());
                            ps.executeUpdate();
                        }
                        eUpd++;
                    } else if (e.getId() != null) {
                        try (PreparedStatement ps = c.prepareStatement(EMP_INSERT_WITH_ID)) {
                            bind(ps, e);
                            ps.setInt(9, e.getId());
                            ps.executeUpdate();
                        }
                        eIns++;
                    } else {
                        try (PreparedStatement ps = c.prepareStatement(EMP_INSERT)) {
                            bind(ps, e);
                            ps.executeUpdate();
                        }
                        eIns++;
                    }
                }
                try (Statement st = c.createStatement()) {
                    st.execute(SYNC_SEQUENCES);
                }
                c.commit();
                return new ImportResult(dIns, dUpd, eIns, eUpd);
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw DataAccessException.from("Імпорт даних (зміни скасовано)", e);
        }
    }

    private static boolean exists(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void bind(PreparedStatement ps, Employee e) throws SQLException {
        ps.setString(1, e.getFirstName());
        ps.setString(2, e.getLastName());
        ps.setString(3, e.getEmail());
        ps.setString(4, e.getPhone());
        ps.setString(5, e.getPosition());
        ps.setDate(6, Date.valueOf(e.getHireDate()));
        ps.setBigDecimal(7, e.getSalary());
        ps.setInt(8, e.getDepartmentId());
    }
}
