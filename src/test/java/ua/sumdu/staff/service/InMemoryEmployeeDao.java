package ua.sumdu.staff.service;

import ua.sumdu.staff.dao.EmployeeDao;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.model.EmployeeFilter;
import ua.sumdu.staff.model.PayrollSummary;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

class InMemoryEmployeeDao implements EmployeeDao {
    final Map<Integer, Employee> data = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public List<Employee> findAll() {
        return new ArrayList<>(data.values());
    }

    @Override
    public Optional<Employee> findById(Integer id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public Integer insert(Employee e) {
        e.setId(nextId++);
        data.put(e.getId(), e);
        return e.getId();
    }

    @Override
    public boolean update(Employee e) {
        return data.replace(e.getId(), e) != null;
    }

    @Override
    public boolean delete(Integer id) {
        return data.remove(id) != null;
    }

    @Override
    public List<Employee> findByFilter(EmployeeFilter f) {
        Stream<Employee> s = data.values().stream();
        if (f.nameQuery() != null && !f.nameQuery().isBlank()) {
            String q = f.nameQuery().trim().toLowerCase();
            s = s.filter(e -> e.getFirstName().toLowerCase().contains(q));
        }
        if (f.minSalary() != null) s = s.filter(e -> e.getSalary().compareTo(f.minSalary()) >= 0);
        if (f.maxSalary() != null) s = s.filter(e -> e.getSalary().compareTo(f.maxSalary()) <= 0);
        if (f.departmentId() != null) s = s.filter(e -> f.departmentId().equals(e.getDepartmentId()));
        Comparator<Employee> bySalary = Comparator.comparing(Employee::getSalary);
        s = switch (f.salarySort()) {
            case ASC -> s.sorted(bySalary);
            case DESC -> s.sorted(bySalary.reversed());
            case NONE -> s;
        };
        return s.toList();
    }

    @Override
    public boolean updateDepartment(int employeeId, int newDepartmentId) {
        Employee e = data.get(employeeId);
        if (e == null) return false;
        e.setDepartmentId(newDepartmentId);
        return true;
    }

    @Override
    public Optional<PayrollSummary> payrollByDepartment(int departmentId) {
        List<Employee> list = data.values().stream()
                .filter(e -> e.getDepartmentId() == departmentId).toList();
        BigDecimal total = list.stream().map(Employee::getSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(new PayrollSummary(departmentId, "D" + departmentId, list.size(), total,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Override
    public List<PayrollSummary> payrollForAllDepartments() {
        return List.of();
    }
}
