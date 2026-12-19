package ua.sumdu.staff;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ua.sumdu.staff.ui.AppContext;
import ua.sumdu.staff.ui.Alerts;
import ua.sumdu.staff.ui.LoginController;
import ua.sumdu.staff.ui.MainController;

import java.io.IOException;

public class MainApp extends Application {
    public static final String TITLE = "Облік працівників і підрозділів";

    private Stage stage;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws IOException {
        this.stage = primaryStage;
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> Alerts.error("Неочікувана помилка", e));
        showLogin();
    }

    private void showLogin() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ui/login.fxml"));
        Parent root = loader.load();
        LoginController controller = loader.getController();
        controller.setOnSuccess(this::showMain);
        stage.setTitle(TITLE + " – підключення");
        stage.setScene(styled(new Scene(root)));
        stage.setResizable(false);
        stage.show();
    }

    private void showMain() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("ui/main.fxml"));
            Parent root = loader.load();
            MainController controller = loader.getController();
            controller.init(new AppContext());
            stage.hide();
            stage.setTitle(TITLE);
            stage.setScene(styled(new Scene(root, 1200, 720)));
            stage.setResizable(true);
            stage.setMinWidth(980);
            stage.setMinHeight(600);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            Alerts.error("Не вдалося відкрити головне вікно", e);
        }
    }

    static Scene styled(Scene scene) {
        scene.getStylesheets().add(MainApp.class.getResource("ui/style.css").toExternalForm());
        return scene;
    }
}
