package ua.sumdu.staff.ui;

import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.service.EmployeeService;
import ua.sumdu.staff.util.ValidationException;
import ua.sumdu.staff.util.Validator;

import java.time.LocalDate;
import java.util.List;

public class EmployeeDialog extends FormDialog<Employee> {
    private final Employee source;
    private final TextField lastNameField = new TextField();
    private final TextField firstNameField = new TextField();
    private final TextField positionField = new TextField();
    private final ComboBox<Department> departmentBox = new ComboBox<>();
    private final DatePicker hireDatePicker = new DatePicker();
    private final TextField salaryField = new TextField();
    private final TextField emailField = new TextField();
    private final TextField phoneField = new TextField();

    public EmployeeDialog(Employee source, List<Department> departments) {
        super(source == null ? "Новий працівник" : "Редагування працівника",
                source == null ? "Введіть дані нового працівника" : source.getFullName());
        this.source = source;

        departmentBox.getItems().setAll(departments);
        departmentBox.setMaxWidth(Double.MAX_VALUE);
        hireDatePicker.setMaxWidth(Double.MAX_VALUE);
        hireDatePicker.setPromptText("дд.мм.рррр");
        hireDatePicker.setConverter(new javafx.util.converter.LocalDateStringConverter(
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"), null));
        salaryField.setPromptText("Наприклад: 25000.00");
        emailField.setPromptText("name@company.ua");
        phoneField.setPromptText("+380501234567");

        addRow("Прізвище*:", lastNameField);
        addRow("Ім'я*:", firstNameField);
        addRow("Посада*:", positionField);
        addRow("Підрозділ*:", departmentBox);
        addRow("Дата прийняття*:", hireDatePicker);
        addRow("Заробітна плата*, грн:", salaryField);
        addRow("E-mail:", emailField);
        addRow("Телефон:", phoneField);
        finishLayout();

        if (source != null) {
            lastNameField.setText(source.getLastName());
            firstNameField.setText(source.getFirstName());
            positionField.setText(source.getPosition());
            departments.stream().filter(d -> d.getId().equals(source.getDepartmentId()))
                    .findFirst().ifPresent(departmentBox::setValue);
            hireDatePicker.setValue(source.getHireDate());
            salaryField.setText(source.getSalary().toPlainString());
            emailField.setText(source.getEmail());
            phoneField.setText(source.getPhone());
        } else {
            hireDatePicker.setValue(LocalDate.now());
        }
        setOnShown(e -> lastNameField.requestFocus());
    }

    @Override
    protected Employee buildResult() {
        LocalDate date = parseDate();
        Department dept = Validator.required(departmentBox.getValue(), "Підрозділ");
        Employee e = new Employee(
                source == null ? null : source.getId(),
                firstNameField.getText(),
                lastNameField.getText(),
                emailField.getText(),
                phoneField.getText(),
                positionField.getText(),
                date,
                Validator.salary(salaryField.getText(), "Заробітна плата"),
                dept.getId());
        e.setDepartmentName(dept.getName());
        EmployeeService.validate(e);
        return e;
    }

    private LocalDate parseDate() {
        String text = hireDatePicker.getEditor().getText();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return hireDatePicker.getConverter().fromString(text.trim());
        } catch (RuntimeException ex) {
            throw new ValidationException("Дата має бути у форматі дд.мм.рррр.");
        }
    }
}
