package ua.sumdu.staff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import ua.sumdu.staff.dao.DataExchangeDao;
import ua.sumdu.staff.dao.DataExchangeDao.ImportResult;
import ua.sumdu.staff.dao.DepartmentDao;
import ua.sumdu.staff.dao.EmployeeDao;
import ua.sumdu.staff.model.DataSnapshot;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.util.JsonMapper;
import ua.sumdu.staff.util.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DataExchangeService {
    private final DepartmentDao departmentDao;
    private final EmployeeDao employeeDao;
    private final DataExchangeDao exchangeDao;

    public DataExchangeService(DepartmentDao departmentDao, EmployeeDao employeeDao,
                               DataExchangeDao exchangeDao) {
        this.departmentDao = departmentDao;
        this.employeeDao = employeeDao;
        this.exchangeDao = exchangeDao;
    }

    public DataSnapshot exportTo(Path file) throws IOException {
        DataSnapshot snapshot = new DataSnapshot(departmentDao.findAll(), employeeDao.findAll());
        Files.writeString(file, toJson(snapshot));
        return snapshot;
    }

    public ImportResult importFrom(Path file) throws IOException {
        DataSnapshot snapshot = parse(Files.readString(file));
        validate(snapshot);
        return exchangeDao.merge(snapshot.getDepartments(), snapshot.getEmployees());
    }

    public static String toJson(DataSnapshot snapshot) throws JsonProcessingException {
        return JsonMapper.get().writeValueAsString(snapshot);
    }

    public static DataSnapshot parse(String json) {
        try {
            DataSnapshot s = JsonMapper.get().readValue(json, DataSnapshot.class);
            if (s == null) {
                throw new ValidationException("Файл порожній.");
            }
            return s;
        } catch (JsonProcessingException e) {
            throw new ValidationException("Файл не є коректним JSON потрібної структури: "
                    + e.getOriginalMessage());
        }
    }

    public static void validate(DataSnapshot s) {
        List<Department> departments = s.getDepartments() == null ? List.of() : s.getDepartments();
        List<Employee> employees = s.getEmployees() == null ? List.of() : s.getEmployees();
        if (departments.isEmpty() && employees.isEmpty()) {
            throw new ValidationException("Файл не містить ні підрозділів, ні працівників.");
        }
        Set<Integer> deptIds = new HashSet<>();
        Set<String> deptNames = new HashSet<>();
        for (int i = 0; i < departments.size(); i++) {
            Department d = departments.get(i);
            String where = "Підрозділ №" + (i + 1) + ": ";
            if (d == null || d.getId() == null) {
                throw new ValidationException(where + "відсутній ідентифікатор (id).");
            }
            try {
                DepartmentService.validate(d);
            } catch (ValidationException ex) {
                throw new ValidationException(where + ex.getMessage());
            }
            if (!deptIds.add(d.getId())) {
                throw new ValidationException(where + "id " + d.getId() + " повторюється.");
            }
            if (!deptNames.add(d.getName().toLowerCase())) {
                throw new ValidationException(where + "назва «" + d.getName() + "» повторюється.");
            }
        }
        Set<Integer> existingDeptIds = new HashSet<>(deptIds);
        Set<Integer> empIds = new HashSet<>();
        for (int i = 0; i < employees.size(); i++) {
            Employee e = employees.get(i);
            String where = "Працівник №" + (i + 1) + ": ";
            if (e == null) {
                throw new ValidationException(where + "порожній запис.");
            }
            try {
                EmployeeService.validate(e);
            } catch (ValidationException ex) {
                throw new ValidationException(where + ex.getMessage());
            }
            if (e.getId() != null && !empIds.add(e.getId())) {
                throw new ValidationException(where + "id " + e.getId() + " повторюється.");
            }
            if (!existingDeptIds.contains(e.getDepartmentId())) {
                if (!departments.isEmpty()) {
                    throw new ValidationException(where + "посилається на підрозділ id="
                            + e.getDepartmentId() + ", якого немає у файлі.");
                }
            }
        }
    }
}
