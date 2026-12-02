package mx.uv.sgps.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.manager.UserSessionManager;

public class SessionDashboardController {
    @FXML private Label lblName;
    @FXML private Label lblRole;

    @FXML
    private void initialize() {
        User user = UserSessionManager.getCurrentUser();
        if (user != null) {
            lblName.setText("Bienvenido/a, " + user.getFirstName());
            lblRole.setText(user.getRole().name().replace('_', ' '));
        } else {
            lblName.setText("No hay una sesión iniciada.");
        }
    }

    @FXML
    private void handleLogout() {
        AuthenticationNavigation.showLogin();
    }
}
