package mx.uv.sgps.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.service.manager.AccountAccessManager;
import mx.uv.sgps.service.manager.AccountAccessManager.PasswordChange;

public abstract class AccountAccessDashboardController {
    private final AccountAccessManager accountManager = new AccountAccessManager();
    @FXML private VBox vboxForm;
    @FXML private TextField txtInstitutionalEmail;
    @FXML private TextField txtToken;
    @FXML private PasswordField pwdNewPassword;
    @FXML private PasswordField pwdConfirmPassword;
    @FXML private Label lblMinLengthRequirement;
    @FXML private Label lblUppercaseRequirement;
    @FXML private Label lblNumberRequirement;
    @FXML private Label lblSymbolRequirement;
    @FXML private Label lblPasswordMatch;

    protected abstract TokenPurpose getPurpose();

    @FXML
    protected void initialize() {
        pwdNewPassword.textProperty().addListener((observable, oldValue, newValue) -> validatePassword());
        pwdConfirmPassword.textProperty().addListener((observable, oldValue, newValue) -> validatePassword());
        validatePassword();
    }

    @FXML
    protected void handleSendToken() {
        String email = txtInstitutionalEmail.getText();
        AuthenticationTask.run(vboxForm, () -> {
            accountManager.requestToken(email, getPurpose());
            return null;
        }, result -> AuthenticationAlerts.showInformation(
                "Si la cuenta permite esta operación, recibirás un token en tu correo."));
    }

    @FXML
    protected void handleSavePassword() {
        PasswordChange request = new PasswordChange(txtInstitutionalEmail.getText(),
                txtToken.getText(), pwdNewPassword.getText());
        String confirmation = pwdConfirmPassword.getText();
        AuthenticationTask.run(vboxForm, () -> {
            accountManager.changePassword(request, confirmation, getPurpose());
            return null;
        }, result -> handleSuccess());
    }

    private void handleSuccess() {
        pwdNewPassword.clear();
        pwdConfirmPassword.clear();
        txtToken.clear();
        AuthenticationAlerts.showInformation(getPurpose() == TokenPurpose.ACTIVATION
                ? "Cuenta activada correctamente." : "Contraseña actualizada correctamente.");
        AuthenticationNavigation.showLogin();
    }

    private void validatePassword() {
        String password = pwdNewPassword.getText();
        String confirmation = pwdConfirmPassword.getText();
        setRequirement(lblMinLengthRequirement, password.length() >= 8 && password.length() <= 64);
        setRequirement(lblUppercaseRequirement, password.matches(".*[A-Z].*"));
        setRequirement(lblNumberRequirement, password.matches(".*[0-9].*"));
        setRequirement(lblSymbolRequirement, password.matches(".*[@#$%^&+=!].*"));
        lblPasswordMatch.setVisible(!confirmation.isEmpty());
        lblPasswordMatch.setManaged(!confirmation.isEmpty());
        lblPasswordMatch.setText(password.equals(confirmation) ? "Las contraseñas coinciden"
                : "Las contraseñas no coinciden");
        setRequirement(lblPasswordMatch, password.equals(confirmation));
    }

    private void setRequirement(Label label, boolean valid) {
        label.setStyle(valid ? "-fx-text-fill: #16803C;" : "-fx-text-fill: #6B7280;");
    }

    @FXML
    protected void handleBackToLogin() {
        AuthenticationNavigation.showLogin();
    }
}
