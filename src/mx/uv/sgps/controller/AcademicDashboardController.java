package mx.uv.sgps.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.service.manager.OperationContextManager;
import mx.uv.sgps.service.manager.UserSessionManager;

/**
 *
 * @author brian
 */
public class AcademicDashboardController {

    private static final Logger LOGGER =
            Logger.getLogger(AcademicDashboardController.class.getName());
    private static final String VIEW_PATH = "/mx/uv/sgps/view/fxml/";
    private static final String ACTIVE_STYLE = "nav-active";
    private static final String INACTIVE_STYLE = "nav-button";

    @FXML
    private StackPane contentHost;
    @FXML
    private VBox boxNavigation;
    @FXML
    private Label lblName;
    @FXML
    private Label lblRole;

    private final List<Button> navigationButtons = new ArrayList<>();

    @FXML
    private void initialize() {
        User session = UserSessionManager.getCurrentUser();

        if (session == null) {
            contentHost.setDisable(true);
            return;
        }

        lblName.setText(OperationContextManager.getFullName(session));
        lblRole.setText(roleText(session.getRole()));
        buildNavigation(session.getRole());
    }

    @FXML
    private void handleLogout() {
        if (!contentHost.isDisabled()) {
            AuthenticationNavigation.showLogin();
        }
    }

    private void buildNavigation(UserRole role) {

        if (role == UserRole.COORDINADOR) {
            addModule("Asignación de áreas",
                    "AreaAssignmentDashboard.fxml");

            addModule("Validar constancias",
                    "GUIValidateConstancy.fxml");
        }

        if (role == UserRole.ESTUDIANTE) {
            addModule("Inscripción a cursos",
                    "EnrollmentDashboard.fxml");
        }

        if (role == UserRole.COORDINADOR || role == UserRole.TUTOR) {
            addModule("Guardias", "GuardDashboard.fxml");
            addModule("Calificaciones", "GradeDashboard.fxml");
            addModule("Asistencias", "AttendanceDashboard.fxml");
        }

        addModule("Horarios", "ScheduleDashboard.fxml");

        if (!navigationButtons.isEmpty()) {
            navigationButtons.get(0).fire();
        }
    }

    private void addModule(String title, String view) {
        Button button = new Button(title);

        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add(INACTIVE_STYLE);
        button.setOnAction(event -> showModule(button, view));
        navigationButtons.add(button);
        boxNavigation.getChildren().add(button);
    }

    private void showModule(Button selected, String view) {
        if (!contentHost.getChildren().isEmpty()
                && contentHost.getChildren().get(0).isDisabled()) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(VIEW_PATH + view));
            Parent root = loader.load();

            contentHost.getChildren().setAll(root);

            for (Button button : navigationButtons) {
                button.getStyleClass().setAll("button", INACTIVE_STYLE);
            }

            selected.getStyleClass().setAll("button", ACTIVE_STYLE);
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la vista " + view + ".", exception);
            AuthenticationAlerts.showError("No se pudo abrir el módulo solicitado.");
        }
    }

    private String roleText(UserRole role) {
        switch (role) {
            case COORDINADOR:
                return "Coordinador";
            case TUTOR:
                return "Tutor";
            default:
                return "Estudiante";
        }
    }
}
