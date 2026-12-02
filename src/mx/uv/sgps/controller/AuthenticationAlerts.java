package mx.uv.sgps.controller;

import javafx.scene.control.Alert;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.service.exception.BusinessException;

final class AuthenticationAlerts {
    private AuthenticationAlerts() {
    }

    static void showError(String message) {
        show(Alert.AlertType.ERROR, "SGPS", message);
    }

    static void showInformation(String message) {
        show(Alert.AlertType.INFORMATION, "SGPS", message);
    }

    static void showFailure(Throwable exception) {
        if (exception instanceof BusinessException) {
            showError(exception.getMessage());
        } else if (exception instanceof DataAccessException) {
            showError("No se pudo completar la operación. Verifica la conexión o configuración e intenta nuevamente.");
        } else {
            showError("Ocurrió un error inesperado. No se completó la operación.");
        }
    }

    private static void show(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
