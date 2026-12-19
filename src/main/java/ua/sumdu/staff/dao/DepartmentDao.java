package ua.sumdu.staff.dao;

import ua.sumdu.staff.model.Department;

public interface DepartmentDao extends CrudDao<Department, Integer> {
    int countEmployees(int departmentId);
}
