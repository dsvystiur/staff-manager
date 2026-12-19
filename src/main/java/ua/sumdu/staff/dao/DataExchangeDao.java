package ua.sumdu.staff.dao;

import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;

import java.util.List;

public interface DataExchangeDao {
    record ImportResult(int departmentsInserted, int departmentsUpdated,
                        int employeesInserted, int employeesUpdated) {
    }

    ImportResult merge(List<Department> departments, List<Employee> employees);
}
