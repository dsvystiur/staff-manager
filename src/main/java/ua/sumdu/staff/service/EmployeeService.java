package ua.sumdu.staff.service;

import ua.sumdu.staff.dao.EmployeeDao;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.model.EmployeeFilter;
import ua.sumdu.staff.model.PayrollSummary;
import ua.sumdu.staff.util.ValidationException;
import ua.sumdu.staff.util.Validator;

import java.util.List;

public class EmployeeService {
    private final EmployeeDao dao;

    public EmployeeService(EmployeeDao dao) {
        this.dao = dao;
    }

    public List<Employee> getAll() {
        return dao.findAll();
    }

    public List<Employee> search(EmployeeFilter filter) {
        Validator.salaryRange(filter.minSalary(), filter.maxSalary());
        return dao.findByFilter(filter);
    }

    public Employee save(Employee e) {
        validate(e);
        if (e.getId() == null) {
            dao.insert(e);
        } else if (!dao.update(e)) {
            throw new ValidationException("Працівника не знайдено – можливо, його вже видалено.");
        }
        return e;
    }

    public void delete(Employee e) {
        if (!dao.delete(e.getId())) {
            throw new ValidationException("Працівника не знайдено – можливо, його вже видалено.");
        }
    }

    public void transfer(Employee employee, Department target) {
        Validator.required(employee, "Працівник");
        Validator.required(target, "Новий підрозділ");
        if (target.getId().equals(employee.getDepartmentId())) {
            throw new ValidationException("Працівник уже працює в підрозділі «" + target.getName() + "».");
        }
        if (!dao.updateDepartment(employee.getId(), target.getId())) {
            throw new ValidationException("Працівника не знайдено – можливо, його вже видалено.");
        }
        employee.setDepartmentId(target.getId());
        employee.setDepartmentName(target.getName());
    }

    public PayrollSummary payroll(Department department) {
        Validator.required(department, "Підрозділ");
        return dao.payrollByDepartment(department.getId())
                .orElseThrow(() -> new ValidationException("Підрозділ не знайдено."));
    }

    public List<PayrollSummary> payrollForAll() {
        return dao.payrollForAllDepartments();
    }

    public static void validate(Employee e) {
        e.setFirstName(Validator.personName(e.getFirstName(), "Ім'я"));
        e.setLastName(Validator.personName(e.getLastName(), "Прізвище"));
        e.setEmail(Validator.email(e.getEmail()));
        e.setPhone(Validator.phone(e.getPhone()));
        e.setPosition(Validator.requireText(e.getPosition(), "Посада", 100));
        e.setHireDate(Validator.hireDate(e.getHireDate()));
        e.setSalary(Validator.checkSalary(e.getSalary(), "Заробітна плата"));
        Validator.required(e.getDepartmentId(), "Підрозділ");
    }
}
