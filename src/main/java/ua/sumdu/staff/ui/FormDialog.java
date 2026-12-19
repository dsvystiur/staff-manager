package ua.sumdu.staff.ui;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import ua.sumdu.staff.MainApp;

public abstract class FormDialog<T> extends Dialog<T> {
    protected final GridPane grid = new GridPane();
    private final Label errorLabel = new Label();
    private int row;
    private T result;

    protected FormDialog(String title, String header) {
        setTitle(title);
        setHeaderText(header);
        getDialogPane().getStylesheets().add(
                MainApp.class.getResource("ui/style.css").toExternalForm());

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16, 20, 8, 20));
        ColumnConstraints labels = new ColumnConstraints(175);
        ColumnConstraints fields = new ColumnConstraints(280);
        fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, fields);
        errorLabel.getStyleClass().add("error-text");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(430);

        ButtonType save = new ButtonType("Зберегти", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(save, cancel);
        getDialogPane().setContent(grid);

        Button saveButton = (Button) getDialogPane().lookupButton(save);
        saveButton.getStyleClass().add("primary");

        saveButton.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                result = buildResult();
            } catch (RuntimeException ex) {
                errorLabel.setText(ex.getMessage());
                ev.consume();
            }
        });
        setResultConverter(bt -> bt == save ? result : null);
    }

    protected void addRow(String label, Node field) {
        grid.addRow(row++, new Label(label), field);
    }

    protected void finishLayout() {
        grid.add(errorLabel, 0, row++, 2, 1);
    }

    protected abstract T buildResult();
}
