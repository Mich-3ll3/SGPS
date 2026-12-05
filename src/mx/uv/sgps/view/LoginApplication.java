package mx.uv.sgps;

import javafx.application.Application;
import javafx.stage.Stage;
import mx.uv.sgps.controller.AuthenticationNavigation;

public class LoginApplication extends Application {
    @Override
    public void start(Stage primaryStage) {
        AuthenticationNavigation.initialize(primaryStage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
