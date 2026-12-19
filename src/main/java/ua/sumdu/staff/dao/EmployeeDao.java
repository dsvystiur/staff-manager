package ua.sumdu.staff.dao;

import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.model.EmployeeFilter;
import ua.sumdu.staff.model.PayrollSummary;

import java.util.List;
import java.util.Optional;

public interface EmployeeDao extends CrudDao<Employee, Integer> {
    List<Employee> findByFilter(EmployeeFilter filter);

    boolean updateDepartment(int employeeId, int newDepartmentId);

    Optional<PayrollSummary> payrollByDepartment(int departmentId);

    List<PayrollSummary> payrollForAllDepartments();
}
