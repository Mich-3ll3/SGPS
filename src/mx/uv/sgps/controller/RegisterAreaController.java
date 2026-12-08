package mx.uv.sgps.controller;

import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.manager.AreaManager;

public class RegisterAreaController {
    private static final Logger LOGGER = Logger.getLogger(RegisterAreaController.class.getName());
    private AreaManager manager = new AreaManager();

    @FXML private VBox form;
    @FXML private TextField txtCode;
    @FXML private TextField txtName;
    @FXML private TextArea txtDescription;

    void configure(AreaManager manager) {
        this.manager = manager;
    }

    @FXML
    private void handleRegister() {
        Area area = new Area(txtCode.getText(), txtName.getText(), txtDescription.getText());
        Task<Integer> task = new Task<Integer>() {
            @Override
            protected Integer call() throws BusinessException, ServiceException {
                return manager.register(area);
            }
        };
        form.setDisable(true);
        task.setOnSucceeded(event -> {
            form.setDisable(false);
            AuthenticationAlerts.showInformation("Registro Exitoso");
            clearForm();
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            showRegistrationFailure(task.getException());
        });
        Thread thread = new Thread(task, "sgps-area-registration");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void handleCancel() {
        clearForm();
        AuthenticationAlerts.showInformation("Registro Cancelado");
    }

    private void clearForm() {
        txtCode.clear();
        txtName.clear();
        txtDescription.clear();
        txtCode.requestFocus();
    }

    private void showRegistrationFailure(Throwable exception) {
        if (exception instanceof ServiceException) {
            LOGGER.log(Level.SEVERE, "Error al registrar el área.", exception);
            AuthenticationAlerts.showError("Error de conexión con la base de datos");
        } else {
            AuthenticationAlerts.showFailure(exception);
        }
    }
}
