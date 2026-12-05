package mx.uv.sgps.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.validation.AuthenticationValidator;
import mx.uv.sgps.service.manager.LoginManager;
import mx.uv.sgps.service.manager.UserSessionManager;

public class LoginDashboardController {
    private final LoginManager loginManager = new LoginManager();
    @FXML private VBox vboxForm;
    @FXML private TextField txtEmail;
    @FXML private PasswordField pwdPassword;
    @FXML private TextField txtVisiblePassword;
    @FXML private Label lblEmailError;
    @FXML private Button btnLogin;
    @FXML private Button btnTogglePasswordVisibility;
    private boolean passwordVisible;

    @FXML
    private void initialize() {
        txtEmail.textProperty().addListener((observable, oldValue, newValue) -> validateInputs());
        pwdPassword.textProperty().addListener((observable, oldValue, newValue) -> validateInputs());
        txtVisiblePassword.textProperty().bindBidirectional(pwdPassword.textProperty());
        txtVisiblePassword.managedProperty().bind(txtVisiblePassword.visibleProperty());
        pwdPassword.managedProperty().bind(pwdPassword.visibleProperty());
        validateInputs();
    }

    @FXML
    private void handleBtnLoginClick() {
        if (btnLogin.isDisabled()) {
            return;
        }
        String email = txtEmail.getText().trim();
        String password = pwdPassword.getText();
        AuthenticationTask.run(vboxForm, () -> loginManager.login(email, password),
                this::handleLoginSuccess);
    }

    private void handleLoginSuccess(User user) {
        pwdPassword.clear();
        UserSessionManager.setCurrentUser(user);
        AuthenticationNavigation.showDashboard(user);
    }

    @FXML
    private void handleTogglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        txtVisiblePassword.setVisible(passwordVisible);
        pwdPassword.setVisible(!passwordVisible);
        btnTogglePasswordVisibility.setText(passwordVisible ? "Ocultar" : "Mostrar");
    }

    private void validateInputs() {
        String email = txtEmail.getText().trim();
        boolean validEmail = AuthenticationValidator.isValidEmail(email);
        boolean showError = !email.isEmpty() && !validEmail;
        lblEmailError.setVisible(showError);
        lblEmailError.setManaged(showError);
        btnLogin.setDisable(!validEmail || pwdPassword.getText().isEmpty()
                || pwdPassword.getText().length() > 64);
    }

    @FXML
    private void handleOpenActivationView() {
        AuthenticationNavigation.showAccountView(TokenPurpose.ACTIVATION);
    }

    @FXML
    private void handleOpenForgotPasswordView() {
        AuthenticationNavigation.showAccountView(TokenPurpose.RECOVERY);
    }
}
