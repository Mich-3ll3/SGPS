package mx.uv.sgps.controller;

import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.manager.TutorManager;

public class RegisterTutorController {
    private static final Logger LOGGER =
            Logger.getLogger(RegisterTutorController.class.getName());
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

    private TutorManager manager;
    private Runnable onBack;
    private int pendingUserId;

    void configure(TutorManager manager, Runnable onBack) {
        this.manager = manager;
        this.onBack = onBack;
    }

    @FXML
    private void handleRegister() {
        if (pendingUserId > 0) {
            return;
        }
        Tutor tutor = readTutor();
        AuthenticationTask.run(form, () -> register(tutor),
                sent -> handleRegistrationResult(tutor, sent));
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

    private Tutor readTutor() {
        User user = new User();
        user.setInstitutionalEmail(txtEmail.getText());
        user.setFirstName(txtFirstName.getText());
        user.setPaternalSurname(txtPaternalSurname.getText());
        user.setMaternalSurname(txtMaternalSurname.getText());
        Tutor tutor = new Tutor();
        tutor.setUser(user);
        tutor.setPersonnelNumber(txtPersonnelNumber.getText());
        return tutor;
    }

    private boolean register(Tutor tutor) throws BusinessException, ServiceException {
        try {
            return manager.register(tutor);
        } catch (ServiceException exception) {
            if (tutor.getUserId() > 0 && MAIL_FAILURE.equals(exception.getMessage())) {
                LOGGER.log(Level.WARNING, "Registro confirmado; falló el envío de activación.", exception);
                return false;
            }
            throw exception;
        }
    }

    private void handleRegistrationResult(Tutor tutor, boolean sent) {
        if (sent) {
            AuthenticationAlerts.showInformation("Registro Exitoso");
            resetForm();
            return;
        }
        pendingUserId = tutor.getUserId();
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
