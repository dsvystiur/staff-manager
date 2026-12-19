package ua.sumdu.staff.ui;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import ua.sumdu.staff.util.DataAccessException;
import ua.sumdu.staff.util.ValidationException;

import java.util.Optional;

public final class Alerts {
    private Alerts() {
    }

    public static void info(String header, String text) {
        show(Alert.AlertType.INFORMATION, "Інформація", header, text);
    }

    public static void warning(String header, String text) {
        show(Alert.AlertType.WARNING, "Увага", header, text);
    }

    public static void error(String header, Throwable e) {
        Throwable cause = e;
        while (cause.getCause() != null && !(cause instanceof ValidationException)
                && !(cause instanceof DataAccessException)) {
            cause = cause.getCause();
        }
        if (cause instanceof ValidationException) {
            show(Alert.AlertType.WARNING, "Некоректні дані", header, cause.getMessage());
        } else if (cause instanceof DataAccessException) {
            show(Alert.AlertType.ERROR, "Помилка бази даних", header, cause.getMessage());
        } else {
            show(Alert.AlertType.ERROR, "Помилка", header,
                    cause.getClass().getSimpleName() + ": " + cause.getMessage());
        }
    }

    public static boolean confirm(String header, String text) {
        ButtonType yes = new ButtonType("Так", javafx.scene.control.ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("Ні", javafx.scene.control.ButtonBar.ButtonData.NO);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "", yes, no);
        a.setTitle("Підтвердження");
        a.setHeaderText(header);
        a.getDialogPane().setContent(wrap(text));
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == yes;
    }

    private static void show(Alert.AlertType type, String title, String header, String text) {
        Runnable r = () -> {
            Alert a = new Alert(type);
            a.setTitle(title);
            a.setHeaderText(header);
            a.getDialogPane().setContent(wrap(text));
            a.showAndWait();
        };
        if (Platform.isFxApplicationThread()) r.run(); else Platform.runLater(r);
    }

    private static Label wrap(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setPrefWidth(440);
        l.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        l.setStyle("-fx-padding: 10 14 6 14;");
        return l;
    }
}
