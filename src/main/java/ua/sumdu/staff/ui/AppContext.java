package ua.sumdu.staff.ui;

import ua.sumdu.staff.dao.ConnectionProvider;
import ua.sumdu.staff.dao.DepartmentDao;
import ua.sumdu.staff.dao.EmployeeDao;
import ua.sumdu.staff.dao.JdbcDataExchangeDao;
import ua.sumdu.staff.dao.JdbcDepartmentDao;
import ua.sumdu.staff.dao.JdbcEmployeeDao;
import ua.sumdu.staff.service.DataExchangeService;
import ua.sumdu.staff.service.DepartmentService;
import ua.sumdu.staff.service.EmployeeService;
import ua.sumdu.staff.util.ConnectionManager;

public class AppContext {
    private final DepartmentService departmentService;
    private final EmployeeService employeeService;
    private final DataExchangeService dataExchangeService;

    public AppContext() {
        ConnectionProvider connections = ConnectionManager.getInstance()::getConnection;
        DepartmentDao departmentDao = new JdbcDepartmentDao(connections);
        EmployeeDao employeeDao = new JdbcEmployeeDao(connections);
        this.departmentService = new DepartmentService(departmentDao);
        this.employeeService = new EmployeeService(employeeDao);
        this.dataExchangeService = new DataExchangeService(departmentDao, employeeDao,
                new JdbcDataExchangeDao(connections));
    }

    public DepartmentService departments() { return departmentService; }
    public EmployeeService employees() { return employeeService; }
    public DataExchangeService dataExchange() { return dataExchangeService; }
}
