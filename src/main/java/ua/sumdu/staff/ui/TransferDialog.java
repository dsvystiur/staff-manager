package ua.sumdu.staff.ui;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.model.Employee;
import ua.sumdu.staff.util.ValidationException;
import ua.sumdu.staff.util.Validator;

import java.util.List;

public class TransferDialog extends FormDialog<Department> {
    private final Employee employee;
    private final ComboBox<Department> targetBox = new ComboBox<>();

    public TransferDialog(Employee employee, List<Department> departments) {
        super("Переведення працівника", "Переведення: " + employee.getFullName());
        this.employee = employee;
        targetBox.getItems().setAll(departments.stream()
                .filter(d -> !d.getId().equals(employee.getDepartmentId()))
                .toList());
        targetBox.setMaxWidth(Double.MAX_VALUE);
        targetBox.setPromptText("Оберіть підрозділ");
        addRow("Посада:", new Label(employee.getPosition()));
        addRow("Поточний підрозділ:", new Label(employee.getDepartmentName()));
        addRow("Новий підрозділ*:", targetBox);
        finishLayout();
    }

    @Override
    protected Department buildResult() {
        Department target = Validator.required(targetBox.getValue(), "Новий підрозділ");
        if (target.getId().equals(employee.getDepartmentId())) {
            throw new ValidationException("Оберіть підрозділ, відмінний від поточного.");
        }
        return target;
    }
}
