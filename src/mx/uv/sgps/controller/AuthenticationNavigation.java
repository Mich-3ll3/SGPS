package mx.uv.sgps.controller;

import java.io.IOException;
import java.net.URL;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.manager.UserSessionManager;

public final class AuthenticationNavigation {
    private static final String VIEW_PATH = "/mx/uv/sgps/view/fxml/";
    private static Stage stage;

    private AuthenticationNavigation() {
    }

    public static void initialize(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("SGPS - Sistema de Gestión de Prácticas y Servicio");
        showLogin();
        stage.show();
    }

    public static void showLogin() {
        UserSessionManager.logout();
        showView("LoginDashboard.fxml");
    }

    public static void showAccountView(TokenPurpose purpose) {
        String view = purpose == TokenPurpose.ACTIVATION
                ? "ActivateAccountDashboard.fxml" : "ForgotPasswordDashboard.fxml";
        showView(view);
    }

    public static void showDashboard(User user) {
        if (user == null || user.getRole() == null) {
            showLogin();
            return;
        }
        String view = dashboardFor(user);
        // A temporary authenticated landing page is used when the real view is not ready.
        if (AuthenticationNavigation.class.getResource(VIEW_PATH + view) == null) {
            view = "SessionDashboard.fxml";
        }
        if (!showView(view)) {
            showLogin();
        }
    }

    private static String dashboardFor(User user) {
        switch (user.getRole().name()) {
            case "ADMINISTRADOR": return "AdministratorDashboard.fxml";
            case "PERSONAL_ADMINISTRATIVO": return "AdministrativeStaffDashboard.fxml";
            case "COORDINADOR": return "AcademicDashboard.fxml";
            case "TUTOR": return "AcademicDashboard.fxml";
            case "ESTUDIANTE": return "AcademicDashboard.fxml";
            default: return "SessionDashboard.fxml";
        }
    }

    private static boolean showView(String view) {
        try {
            URL resource = AuthenticationNavigation.class.getResource(VIEW_PATH + view);
            if (resource == null) {
                throw new IOException("Vista no encontrada: " + view);
            }
            Parent root = FXMLLoader.load(resource);
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
            return true;
        } catch (IOException | RuntimeException exception) {
            AuthenticationAlerts.showError("No se pudo abrir la vista " + view + ".");
            java.util.logging.Logger.getLogger(AuthenticationNavigation.class.getName())
                    .log(java.util.logging.Level.SEVERE, "Error al cargar una vista.", exception);
            return false;
        }
    }
}
