package mx.uv.sgps.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.validation.AuthenticationValidation;
import mx.uv.sgps.model.validation.InputValidation;
import mx.uv.sgps.model.validation.UserValidation;
import mx.uv.sgps.service.manager.LoginManager;
import mx.uv.sgps.service.manager.UserSessionManager;
import mx.uv.sgps.utils.TextNormalizer;

public class LoginDashboardController {

    private final LoginManager loginManager = new LoginManager();

    private boolean passwordVisible;

    @FXML
    private VBox vboxForm;

    @FXML
    private TextField txtEmail;

    @FXML
    private PasswordField pwdPassword;

    @FXML
    private TextField txtVisiblePassword;

    @FXML
    private Label lblEmailError;

    @FXML
    private Button btnLogin;

    @FXML
    private Button btnTogglePasswordVisibility;

    @FXML
    private void initialize() {

        txtEmail.textProperty().addListener(
                (observable, oldValue, newValue) -> validateInputs());

        pwdPassword.textProperty().addListener(
                (observable, oldValue, newValue) -> validateInputs());

        txtVisiblePassword.textProperty().bindBidirectional(
                pwdPassword.textProperty());

        txtVisiblePassword.managedProperty().bind(
                txtVisiblePassword.visibleProperty());

        pwdPassword.managedProperty().bind(
                pwdPassword.visibleProperty());

        validateInputs();
    }

    @FXML
    private void handleBtnLoginClick() {

        if (btnLogin.isDisabled()) {
            return;
        }

        String email = TextNormalizer.normalize(txtEmail.getText());
        String password = pwdPassword.getText();

        AuthenticationTask.run(
                vboxForm,
                () -> loginManager.login(email, password),
                this::handleLoginSuccess);
    }

    @FXML
    private void handleTogglePasswordVisibility() {

        passwordVisible = !passwordVisible;

        txtVisiblePassword.setVisible(passwordVisible);
        pwdPassword.setVisible(!passwordVisible);

        if (passwordVisible) {
            btnTogglePasswordVisibility.setText("Ocultar");
        } else {
            btnTogglePasswordVisibility.setText("Mostrar");
        }
    }

    @FXML
    private void handleOpenActivationView() {
        AuthenticationNavigation.showAccountView(TokenPurpose.ACTIVATION);
    }

    @FXML
    private void handleOpenForgotPasswordView() {
        AuthenticationNavigation.showAccountView(TokenPurpose.RECOVERY);
    }

    private void handleLoginSuccess(User user) {

        pwdPassword.clear();

        UserSessionManager.setCurrentUser(user);

        AuthenticationNavigation.showDashboard(user);
    }

    private void validateInputs() {

        String email = TextNormalizer.normalize(txtEmail.getText());

        boolean validEmail =
                UserValidation.isValidInstitutionalEmail(email);

        boolean validPassword =
                AuthenticationValidation.isValidLoginPassword(
                        pwdPassword.getText());

        boolean showError =
                InputValidation.isNotEmpty(email) && !validEmail;

        lblEmailError.setVisible(showError);
        lblEmailError.setManaged(showError);

        btnLogin.setDisable(!validEmail || !validPassword);
    }
}
