package mx.uv.sgps.controller;

import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.AdministrativeStaff;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.manager.AdministrativeStaffManager;

public class RegisterAdministrativeStaffController {
    private static final Logger LOGGER =
            Logger.getLogger(RegisterAdministrativeStaffController.class.getName());
    private static final String MAIL_FAILURE =
            "Registro exitoso, pero no fue posible enviar el correo de activación.";

    @FXML private VBox form;
    @FXML private VBox fields;
    @FXML private TextField txtEmail;
    @FXML private TextField txtFirstName;
    @FXML private TextField txtPaternalSurname;
    @FXML private TextField txtMaternalSurname;
    @FXML private TextField txtPersonnelNumber;
    @FXML private Button btnRegister;
    @FXML private Button btnRetry;
    @FXML private Label lblMailWarning;

    private AdministrativeStaffManager manager;
    private Runnable onBack;
    private int pendingUserId;

    void configure(AdministrativeStaffManager manager, Runnable onBack) {
        this.manager = manager;
        this.onBack = onBack;
    }

    @FXML
    private void handleRegister() {
        if (pendingUserId > 0) {
            return;
        }
        AdministrativeStaff staff = readStaff();
        AuthenticationTask.run(form, () -> register(staff),
                sent -> handleRegistrationResult(staff, sent));
    }

    @FXML
    private void handleRetry() {
        if (pendingUserId <= 0) {
            return;
        }
        int userId = pendingUserId;
        AuthenticationTask.run(form, () -> manager.retryActivationEmail(userId), result -> {
            AuthenticationAlerts.showInformation("Correo de activación enviado.");
            resetForm();
        });
    }

    @FXML
    private void handleCancel() {
        if (pendingUserId <= 0) {
            AuthenticationAlerts.showInformation("Registro Cancelado");
        }
        resetForm();
        onBack.run();
    }

    private AdministrativeStaff readStaff() {
        User user = new User();
        user.setInstitutionalEmail(txtEmail.getText());
        user.setFirstName(txtFirstName.getText());
        user.setPaternalSurname(txtPaternalSurname.getText());
        user.setMaternalSurname(txtMaternalSurname.getText());
        AdministrativeStaff staff = new AdministrativeStaff();
        staff.setUser(user);
        staff.setPersonnelNumber(txtPersonnelNumber.getText());
        return staff;
    }

    private boolean register(AdministrativeStaff staff) throws BusinessException, ServiceException {
        try {
            return manager.register(staff);
        } catch (ServiceException exception) {
            if (staff.getUserId() > 0 && MAIL_FAILURE.equals(exception.getMessage())) {
                LOGGER.log(Level.WARNING, "Registro confirmado; falló el envío de activación.", exception);
                return false;
            }
            throw exception;
        }
    }

    private void handleRegistrationResult(AdministrativeStaff staff, boolean sent) {
        if (sent) {
            AuthenticationAlerts.showInformation("Registro Exitoso");
            resetForm();
            return;
        }
        pendingUserId = staff.getUserId();
        fields.setDisable(true);
        btnRegister.setDisable(true);
        lblMailWarning.setText(MAIL_FAILURE);
        lblMailWarning.setVisible(true);
        lblMailWarning.setManaged(true);
        btnRetry.setVisible(true);
        btnRetry.setManaged(true);
        AuthenticationAlerts.showWarning(MAIL_FAILURE);
    }

    private void resetForm() {
        pendingUserId = 0;
        txtEmail.clear();
        txtFirstName.clear();
        txtPaternalSurname.clear();
        txtMaternalSurname.clear();
        txtPersonnelNumber.clear();
        fields.setDisable(false);
        btnRegister.setDisable(false);
        lblMailWarning.setVisible(false);
        lblMailWarning.setManaged(false);
        btnRetry.setVisible(false);
        btnRetry.setManaged(false);
    }
}
