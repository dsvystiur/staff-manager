package ua.sumdu.staff.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import ua.sumdu.staff.util.ConnectionManager;
import ua.sumdu.staff.util.Validator;

import java.util.prefs.Preferences;

public class LoginController {
    private static final Preferences PREFS = Preferences.userNodeForPackage(LoginController.class);

    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private TextField databaseField;
    @FXML private TextField userField;
    @FXML private PasswordField passwordField;
    @FXML private Button connectButton;
    @FXML private Label statusLabel;

    private Runnable onSuccess = () -> { };

    public void setOnSuccess(Runnable onSuccess) {
        this.onSuccess = onSuccess;
    }

    @FXML
    private void initialize() {
        hostField.setText(PREFS.get("host", "localhost"));
        portField.setText(PREFS.get("port", "5432"));
        databaseField.setText(PREFS.get("database", "staff_db"));
        userField.setText(PREFS.get("user", "postgres"));
    }

    @FXML
    private void onConnect() {
        String host;
        int port;
        String db;
        String user;
        try {
            host = Validator.requireText(hostField.getText(), "Хост", 255);
            port = Validator.port(portField.getText());
            db = Validator.requireText(databaseField.getText(), "База даних", 63);
            user = Validator.requireText(userField.getText(), "Користувач", 63);
        } catch (RuntimeException e) {
            Alerts.error("Перевірте параметри підключення", e);
            return;
        }
        char[] password = passwordField.getText().toCharArray();
        String url = ConnectionManager.buildUrl(host, port, db);

        setBusy(true);
        Background.run(() -> {
            ConnectionManager.getInstance().configure(url, user, password);
            return null;
        }, ignored -> {
            PREFS.put("host", host);
            PREFS.put("port", String.valueOf(port));
            PREFS.put("database", db);
            PREFS.put("user", user);
            onSuccess.run();
        }, "Не вдалося підключитися до бази даних", () -> setBusy(false));
    }

    private void setBusy(boolean busy) {
        connectButton.setDisable(busy);
        statusLabel.setText(busy ? "Підключення…" : "");
    }
}
