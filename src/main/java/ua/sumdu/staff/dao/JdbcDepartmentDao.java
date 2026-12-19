package ua.sumdu.staff.dao;

import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcDepartmentDao implements DepartmentDao {
    private static final String SELECT_ALL =
            "SELECT department_id, department_name, location FROM departments ORDER BY department_name";
    private static final String SELECT_BY_ID =
            "SELECT department_id, department_name, location FROM departments WHERE department_id = ?";
    private static final String INSERT =
            "INSERT INTO departments (department_name, location) VALUES (?, ?)";
    private static final String UPDATE =
            "UPDATE departments SET department_name = ?, location = ? WHERE department_id = ?";
    private static final String DELETE =
            "DELETE FROM departments WHERE department_id = ?";
    private static final String COUNT_EMPLOYEES =
            "SELECT COUNT(*) FROM employees WHERE department_id = ?";

    private final ConnectionProvider connections;

    public JdbcDepartmentDao(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public List<Department> findAll() {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<Department> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw DataAccessException.from("Завантаження підрозділів", e);
        }
    }

    @Override
    public Optional<Department> findById(Integer id) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.from("Пошук підрозділу", e);
        }
    }

    @Override
    public Integer insert(Department d) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, d.getName());
            ps.setString(2, d.getLocation());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                int id = keys.getInt(1);
                d.setId(id);
                return id;
            }
        } catch (SQLException e) {
            throw DataAccessException.from("Додавання підрозділу", e);
        }
    }

    @Override
    public boolean update(Department d) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(UPDATE)) {
            ps.setString(1, d.getName());
            ps.setString(2, d.getLocation());
            ps.setInt(3, d.getId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw DataAccessException.from("Редагування підрозділу", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw DataAccessException.from("Видалення підрозділу", e);
        }
    }

    @Override
    public int countEmployees(int departmentId) {
        try (Connection c = connections.getConnection();
             PreparedStatement ps = c.prepareStatement(COUNT_EMPLOYEES)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw DataAccessException.from("Підрахунок працівників", e);
        }
    }

    static Department map(ResultSet rs) throws SQLException {
        return new Department(
                rs.getInt("department_id"),
                rs.getString("department_name"),
                rs.getString("location"));
    }
}
