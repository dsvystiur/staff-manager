package ua.sumdu.staff.ui;

import javafx.scene.control.TextField;
import ua.sumdu.staff.model.Department;
import ua.sumdu.staff.service.DepartmentService;

public class DepartmentDialog extends FormDialog<Department> {
    private final Department source;
    private final TextField nameField = new TextField();
    private final TextField locationField = new TextField();

    public DepartmentDialog(Department source) {
        super(source == null ? "Новий підрозділ" : "Редагування підрозділу",
                source == null ? "Введіть дані нового підрозділу" : "Підрозділ: " + source.getName());
        this.source = source;
        nameField.setPromptText("Наприклад: Відділ розробки ПЗ");
        locationField.setPromptText("Необов'язково");
        addRow("Назва*:", nameField);
        addRow("Розташування:", locationField);
        finishLayout();
        if (source != null) {
            nameField.setText(source.getName());
            locationField.setText(source.getLocation());
        }
        setOnShown(e -> nameField.requestFocus());
    }

    @Override
    protected Department buildResult() {
        Department d = new Department(source == null ? null : source.getId(),
                nameField.getText(), locationField.getText());
        DepartmentService.validate(d);
        return d;
    }
}
