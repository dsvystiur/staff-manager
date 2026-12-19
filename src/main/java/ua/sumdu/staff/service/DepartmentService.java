package ua.sumdu.staff.service;

import ua.sumdu.staff.dao.DepartmentDao;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.util.ValidationException;
import ua.sumdu.staff.util.Validator;

import java.util.List;

public class DepartmentService {
    private final DepartmentDao dao;

    public DepartmentService(DepartmentDao dao) {
        this.dao = dao;
    }

    public List<Department> getAll() {
        return dao.findAll();
    }

    public Department save(Department d) {
        validate(d);
        if (d.getId() == null) {
            dao.insert(d);
        } else if (!dao.update(d)) {
            throw new ValidationException("Підрозділ не знайдено – можливо, його вже видалено.");
        }
        return d;
    }

    public void delete(Department d) {
        int count = dao.countEmployees(d.getId());
        if (count > 0) {
            throw new ValidationException("Неможливо видалити підрозділ «" + d.getName() + "»: у ньому "
                    + count + " працівник(ів). Спочатку переведіть або видаліть їх.");
        }
        dao.delete(d.getId());
    }

    public static void validate(Department d) {
        d.setName(Validator.requireText(d.getName(), "Назва підрозділу", 100));
        d.setLocation(Validator.optionalText(d.getLocation(), "Розташування", 100));
    }
}
