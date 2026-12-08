package mx.uv.sgps.controller;

import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.scene.control.Alert;

import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;

final class AuthenticationAlerts {

    private static final Logger LOGGER =
            Logger.getLogger(AuthenticationAlerts.class.getName());

    private static final String APPLICATION_TITLE = "SGPS";

    private AuthenticationAlerts() {
    }

    static void showError(String message) {
        show(Alert.AlertType.ERROR, APPLICATION_TITLE, message);
    }

    static void showInformation(String message) {
        show(Alert.AlertType.INFORMATION, APPLICATION_TITLE, message);
    }

    static void showWarning(String message) {
        show(Alert.AlertType.WARNING, APPLICATION_TITLE, message);
    }

    static void showFailure(Throwable exception) {

        if (exception instanceof BusinessException) {

            showWarning(exception.getMessage());

        } else if (exception instanceof ServiceException) {

            LOGGER.log(Level.SEVERE,
                    "Error durante la operación de autenticación.",
                    exception);

            showError("No se pudo completar la operación. "
                    + "Intenta nuevamente.");

        } else {

            LOGGER.log(Level.SEVERE,
                    "Error inesperado durante la autenticación.",
                    exception);

            showError("Ocurrió un error inesperado. "
                    + "No se pudo completar la operación.");
        }
    }

    private static void show(Alert.AlertType type, String title,
            String content) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}