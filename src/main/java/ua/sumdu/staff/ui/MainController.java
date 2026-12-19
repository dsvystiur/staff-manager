package ua.sumdu.staff.ui;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import ua.sumdu.staff.MainApp;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.model.EmployeeFilter;
import ua.sumdu.staff.model.PayrollSummary;
import ua.sumdu.staff.util.ConnectionManager;
import ua.sumdu.staff.util.Validator;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

public class MainController {
    private static final Department ALL = new Department(null, "Усі підрозділи", null);

    @FXML private TableView<Employee> employeeTable;
    @FXML private TableView<Department> departmentTable;
    @FXML private TextField nameSearchField;
    @FXML private TextField minSalaryField;
    @FXML private TextField maxSalaryField;
    @FXML private ComboBox<Department> departmentFilterBox;
    @FXML private ComboBox<EmployeeFilter.SortOrder> sortBox;
    @FXML private Button editEmployeeButton;
    @FXML private Button deleteEmployeeButton;
    @FXML private Button transferButton;
    @FXML private Button editDepartmentButton;
    @FXML private Button deleteDepartmentButton;
    @FXML private Label employeeSummaryLabel;
    @FXML private Label departmentSummaryLabel;
    @FXML private ComboBox<Department> payrollDepartmentBox;
    @FXML private Label pDeptLabel, pCountLabel, pTotalLabel, pAvgLabel, pMinLabel, pMaxLabel, pShareLabel;
    @FXML private Label companyTotalLabel;
    @FXML private BarChart<String, Number> payrollChart;
    @FXML private Label connectionLabel;
    @FXML private Label statusLabel;

    private final ObservableList<Employee> employees = FXCollections.observableArrayList();
    private final ObservableList<Department> departments = FXCollections.observableArrayList();
    private AppContext ctx;

    public void init(AppContext context) {
        this.ctx = context;
        ConnectionManager cm = ConnectionManager.getInstance();
        connectionLabel.setText("Підключено: " + cm.getUser() + " @ " + cm.getUrl());
        refreshAll();
    }

    @FXML
    private void initialize() {
        setupEmployeeTable();
        setupDepartmentTable();
        sortBox.getItems().setAll(EmployeeFilter.SortOrder.values());
        sortBox.setValue(EmployeeFilter.SortOrder.NONE);
        departmentFilterBox.setValue(ALL);
        payrollDepartmentBox.setItems(departments);
        payrollDepartmentBox.valueProperty().addListener((o, a, b) -> {
            if (b != null) onCalculatePayroll();
        });

        editEmployeeButton.disableProperty().bind(employeeTable.getSelectionModel().selectedItemProperty().isNull());
        deleteEmployeeButton.disableProperty().bind(employeeTable.getSelectionModel().selectedItemProperty().isNull());
        transferButton.disableProperty().bind(employeeTable.getSelectionModel().selectedItemProperty().isNull());
        editDepartmentButton.disableProperty().bind(departmentTable.getSelectionModel().selectedItemProperty().isNull());
        deleteDepartmentButton.disableProperty().bind(departmentTable.getSelectionModel().selectedItemProperty().isNull());
        departmentSummaryLabel.textProperty().bind(Bindings.concat("Усього підрозділів: ", Bindings.size(departments)));
        clearPayrollCard();

        javafx.scene.chart.NumberAxis y = (javafx.scene.chart.NumberAxis) payrollChart.getYAxis();
        y.setTickLabelFormatter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Number n) {
                return String.format(java.util.Locale.ROOT, "%,d", n.longValue()).replace(',', ' ');
            }

            @Override
            public Number fromString(String s) {
                return Long.parseLong(s.replace(" ", ""));
            }
        });
    }

    private void setupEmployeeTable() {
        employeeTable.getColumns().setAll(List.of(
                column("ID", 50, Employee::getId),
                column("Прізвище", 120, Employee::getLastName),
                column("Ім'я", 100, Employee::getFirstName),
                column("Посада", 170, Employee::getPosition),
                column("Підрозділ", 160, Employee::getDepartmentName),
                formatted("Дата прийняття", 110, Employee::getHireDate, Formats::date),
                formatted("Заробітна плата", 130, Employee::getSalary, Formats::money),
                column("E-mail", 170, Employee::getEmail),
                column("Телефон", 120, Employee::getPhone)));
        employeeTable.getColumns().get(0).setMinWidth(45);
        employeeTable.getColumns().get(0).setMaxWidth(70);
        employeeTable.getColumns().get(6).setStyle("-fx-alignment: CENTER-RIGHT;");
        employeeTable.setItems(employees);
        employeeTable.setRowFactory(tv -> {
            TableRow<Employee> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getButton() == MouseButton.PRIMARY && ev.getClickCount() == 2 && !row.isEmpty()) {
                    onEditEmployee();
                }
            });
            return row;
        });
    }

    private void setupDepartmentTable() {
        departmentTable.getColumns().setAll(List.of(
                column("ID", 60, Department::getId),
                column("Назва підрозділу", 300, Department::getName),
                column("Розташування", 300, Department::getLocation)));
        departmentTable.getColumns().get(0).setMinWidth(45);
        departmentTable.getColumns().get(0).setMaxWidth(80);
        departmentTable.setItems(departments);
        departmentTable.setRowFactory(tv -> {
            TableRow<Department> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) onEditDepartment();
            });
            return row;
        });
    }

    private static <S, V> TableColumn<S, V> column(String title, double width, Function<S, V> getter) {
        TableColumn<S, V> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(getter.apply(cd.getValue())));
        return c;
    }

    private static <S, V> TableColumn<S, V> formatted(String title, double width, Function<S, V> getter,
                                                      Function<V, String> format) {
        TableColumn<S, V> c = column(title, width, getter);
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(V item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : format.apply(item));
            }
        });
        return c;
    }

    @FXML
    private void onRefreshAll() {
        refreshAll();
    }

    private void refreshAll() {
        loadDepartments();
        onSearch();
    }

    private void loadDepartments() {
        Background.run(ctx.departments()::getAll, list -> {
            Department filterSel = departmentFilterBox.getValue();
            Department payrollSel = payrollDepartmentBox.getValue();
            departments.setAll(list);
            departmentFilterBox.getItems().setAll(ALL);
            departmentFilterBox.getItems().addAll(list);
            departmentFilterBox.setValue(list.contains(filterSel) ? filterSel : ALL);
            payrollDepartmentBox.setValue(list.contains(payrollSel) ? payrollSel : null);
            loadPayrollChart();
        }, "Не вдалося завантажити підрозділи");
    }

    @FXML
    private void onSearch() {
        EmployeeFilter filter;
        try {
            BigDecimal min = Validator.optionalSalary(minSalaryField.getText(), "ЗП від");
            BigDecimal max = Validator.optionalSalary(maxSalaryField.getText(), "ЗП до");
            Validator.salaryRange(min, max);
            Department d = departmentFilterBox.getValue();
            filter = new EmployeeFilter(nameSearchField.getText(), min, max,
                    d == null ? null : d.getId(), sortBox.getValue());
        } catch (RuntimeException e) {
            Alerts.error("Перевірте параметри фільтра", e);
            return;
        }
        Employee selected = employeeTable.getSelectionModel().getSelectedItem();
        status("Завантаження…");
        Background.run(() -> ctx.employees().search(filter), list -> {
            employees.setAll(list);
            employeeTable.getSortOrder().clear();
            if (selected != null && list.contains(selected)) {
                employeeTable.getSelectionModel().select(selected);
            }
            BigDecimal sum = list.stream().map(Employee::getSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
            employeeSummaryLabel.setText("Знайдено: " + list.size() + "  |  Сума ЗП: " + Formats.money(sum));
            status("Дані оновлено");
        }, "Не вдалося виконати пошук");
    }

    @FXML
    private void onResetFilter() {
        nameSearchField.clear();
        minSalaryField.clear();
        maxSalaryField.clear();
        departmentFilterBox.setValue(ALL);
        sortBox.setValue(EmployeeFilter.SortOrder.NONE);
        onSearch();
    }

    @FXML
    private void onAddEmployee() {
        if (departments.isEmpty()) {
            Alerts.warning("Немає підрозділів", "Спочатку додайте хоча б один підрозділ.");
            return;
        }
        new EmployeeDialog(null, departments).showAndWait().ifPresent(e ->
                Background.run(() -> ctx.employees().save(e), saved -> {
                    status("Додано працівника: " + saved.getFullName());
                    onSearch();
                    loadPayrollChart();
                }, "Не вдалося додати працівника"));
    }

    @FXML
    private void onEditEmployee() {
        Employee sel = employeeTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        new EmployeeDialog(sel, departments).showAndWait().ifPresent(e ->
                Background.run(() -> ctx.employees().save(e), saved -> {
                    status("Збережено зміни: " + saved.getFullName());
                    onSearch();
                    loadPayrollChart();
                }, "Не вдалося зберегти зміни"));
    }

    @FXML
    private void onDeleteEmployee() {
        Employee sel = employeeTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!Alerts.confirm("Видалити працівника?", sel.getFullName() + " (" + sel.getPosition()
                + ") буде видалено з бази даних без можливості відновлення.")) {
            return;
        }
        Background.run(() -> { ctx.employees().delete(sel); return sel; }, e -> {
            status("Видалено працівника: " + e.getFullName());
            onSearch();
            loadPayrollChart();
        }, "Не вдалося видалити працівника");
    }

    @FXML
    private void onTransfer() {
        Employee sel = employeeTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (departments.size() < 2) {
            Alerts.warning("Немає куди переводити", "Для переведення потрібно щонайменше два підрозділи.");
            return;
        }
        new TransferDialog(sel, departments).showAndWait().ifPresent(target -> {
            String from = sel.getDepartmentName();
            Background.run(() -> { ctx.employees().transfer(sel, target); return target; }, t -> {
                status(sel.getFullName() + ": «" + from + "» → «" + t.getName() + "»");
                Alerts.info("Переведення виконано", sel.getFullName() + " переведено з підрозділу «"
                        + from + "» до підрозділу «" + t.getName() + "».");
                onSearch();
                loadPayrollChart();
                if (payrollDepartmentBox.getValue() != null) onCalculatePayroll();
            }, "Не вдалося перевести працівника");
        });
    }

    @FXML
    private void onAddDepartment() {
        new DepartmentDialog(null).showAndWait().ifPresent(d ->
                Background.run(() -> ctx.departments().save(d), saved -> {
                    status("Додано підрозділ: " + saved.getName());
                    loadDepartments();
                }, "Не вдалося додати підрозділ"));
    }

    @FXML
    private void onEditDepartment() {
        Department sel = departmentTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        new DepartmentDialog(sel).showAndWait().ifPresent(d ->
                Background.run(() -> ctx.departments().save(d), saved -> {
                    status("Збережено підрозділ: " + saved.getName());
                    refreshAll();
                }, "Не вдалося зберегти підрозділ"));
    }

    @FXML
    private void onDeleteDepartment() {
        Department sel = departmentTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!Alerts.confirm("Видалити підрозділ?", "Підрозділ «" + sel.getName() + "» буде видалено.")) {
            return;
        }
        Background.run(() -> { ctx.departments().delete(sel); return sel; }, d -> {
            status("Видалено підрозділ: " + d.getName());
            loadDepartments();
        }, "Не вдалося видалити підрозділ");
    }

    @FXML
    private void onCalculatePayroll() {
        Department d = payrollDepartmentBox.getValue();
        if (d == null) {
            Alerts.warning("Не обрано підрозділ", "Оберіть підрозділ для розрахунку фонду заробітної плати.");
            return;
        }
        Background.run(() -> new PayrollResult(ctx.employees().payroll(d), totalOf(ctx.employees().payrollForAll())),
                r -> showPayroll(r.department(), r.companyTotal()),
                "Не вдалося розрахувати фонд заробітної плати");
    }

    private record PayrollResult(PayrollSummary department, BigDecimal companyTotal) {
    }

    private void showPayroll(PayrollSummary p, BigDecimal companyTotal) {
        pDeptLabel.setText(p.departmentName());
        pCountLabel.setText(String.valueOf(p.employeeCount()));
        pTotalLabel.setText(Formats.money(p.totalFund()));
        pAvgLabel.setText(p.employeeCount() == 0 ? "—" : Formats.money(p.averageSalary()));
        pMinLabel.setText(p.employeeCount() == 0 ? "—" : Formats.money(p.minSalary()));
        pMaxLabel.setText(p.employeeCount() == 0 ? "—" : Formats.money(p.maxSalary()));
        pShareLabel.setText(companyTotal.signum() == 0 ? "—"
                : p.totalFund().multiply(BigDecimal.valueOf(100))
                    .divide(companyTotal, 1, RoundingMode.HALF_UP) + " %");
        companyTotalLabel.setText("Загальний фонд ЗП підприємства: " + Formats.money(companyTotal)
                + " (станом на " + Formats.date(LocalDate.now()) + ")");
    }

    private void clearPayrollCard() {
        for (Label l : List.of(pDeptLabel, pCountLabel, pTotalLabel, pAvgLabel, pMinLabel, pMaxLabel, pShareLabel)) {
            l.setText("—");
        }
    }

    private void loadPayrollChart() {
        Background.run(ctx.employees()::payrollForAll, list -> {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (PayrollSummary p : list) {
                series.getData().add(new XYChart.Data<>(p.departmentName(), p.totalFund()));
            }
            payrollChart.getData().setAll(List.of(series));
            companyTotalLabel.setText("Загальний фонд ЗП підприємства: " + Formats.money(totalOf(list)));
        }, "Не вдалося побудувати діаграму");
    }

    private static BigDecimal totalOf(List<PayrollSummary> list) {
        return list.stream().map(PayrollSummary::totalFund).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @FXML
    private void onExport() {
        FileChooser fc = jsonChooser("Експорт даних у JSON");
        fc.setInitialFileName("staff-export-" + LocalDate.now() + ".json");
        File file = fc.showSaveDialog(window());
        if (file != null) exportTo(file);
    }

    void exportTo(File file) {
        Background.run(() -> ctx.dataExchange().exportTo(file.toPath()), s -> {
            status("Експортовано у " + file.getName());
            Alerts.info("Експорт завершено", "У файл «" + file.getName() + "» збережено "
                    + s.getDepartments().size() + " підрозділ(ів) і " + s.getEmployees().size()
                    + " працівник(ів).");
        }, "Не вдалося експортувати дані");
    }

    @FXML
    private void onImport() {
        File file = jsonChooser("Імпорт даних з JSON").showOpenDialog(window());
        if (file != null) importFrom(file);
    }

    void importFrom(File file) {
        if (!Alerts.confirm("Імпортувати дані?", "Записи з файла «" + file.getName() + "» буде додано до БД, "
                + "а записи з однаковими ідентифікаторами – оновлено. Імпорт виконується в одній "
                + "транзакції: у разі помилки жодних змін не буде.")) {
            return;
        }
        Background.run(() -> ctx.dataExchange().importFrom(file.toPath()), r -> {
            status("Імпортовано з " + file.getName());
            Alerts.info("Імпорт завершено",
                    "Підрозділи: додано " + r.departmentsInserted() + ", оновлено " + r.departmentsUpdated() + ".\n"
                    + "Працівники: додано " + r.employeesInserted() + ", оновлено " + r.employeesUpdated() + ".");
            refreshAll();
        }, "Не вдалося імпортувати дані");
    }

    private static FileChooser jsonChooser(String title) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON-файли (*.json)", "*.json"));
        return fc;
    }

    @FXML
    private void onAbout() {
        Alerts.info(MainApp.TITLE, "Курсова робота з дисципліни «Об'єктно-орієнтоване програмування "
                + "на мові Java», варіант 3.\n\nJava 21 · JavaFX · JDBC · PostgreSQL · Jackson");
    }

    @FXML
    private void onExit() {
        Platform.exit();
    }

    private void status(String text) {
        statusLabel.setText(text);
    }

    private Window window() {
        return employeeTable.getScene().getWindow();
    }
}
