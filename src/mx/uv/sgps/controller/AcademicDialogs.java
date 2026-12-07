package mx.uv.sgps.controller;

import java.io.IOException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Modality;
import javafx.stage.Stage;

import mx.uv.sgps.model.pojo.AttendanceStatus;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.WeekDay;

/**
 *
 * @author brian
 */
final class AcademicDialogs {

    private static final Logger LOGGER = Logger.getLogger(AcademicDialogs.class.getName());
    private static final String VIEW_PATH = "/mx/uv/sgps/view/fxml/";

    private AcademicDialogs() {
    }

    enum Dialog {
        GUARD_REGISTER("GuardForm.fxml", "Registrar guardia"),
        GUARD_EDIT("GuardForm.fxml", "Modificar guardia"),
        COURSE_EDIT("UpdateCourseForm.fxml", "Modificar curso");

        private final String view;
        private final String title;

        Dialog(String view, String title) {
            this.view = view;
            this.title = title;
        }
    }

    static <T> void showModal(Node owner, Dialog request, Consumer<T> configure) {
        try {
            FXMLLoader loader = new FXMLLoader(AcademicDialogs.class.getResource(
                    VIEW_PATH + request.view));
            Parent root = loader.load();
            Stage dialog = new Stage();

            dialog.initOwner(owner.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("SGPS - " + request.title);
            dialog.setScene(new Scene(root));
            configure.accept(loader.<T>getController());
            dialog.setOnCloseRequest(event -> {
                if (root.isDisabled()) {
                    event.consume();
                }
            });
            dialog.showAndWait();
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar la vista " + request.view + ".", exception);
            AuthenticationAlerts.showError("No se pudo abrir la ventana solicitada.");
        }
    }

    static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES,
                ButtonType.NO);

        alert.setTitle("SGPS");
        alert.setHeaderText(null);

        return alert.showAndWait().filter(button -> button == ButtonType.YES).isPresent();
    }

    static String statusText(RecordStatus status) {
        if (status == RecordStatus.ACTIVO) {
            return "Activo";
        }

        return "Inactivo";
    }

    static String attendanceText(AttendanceStatus status) {
        if (status == null) {
            return "Pendiente";
        }

        if (status == AttendanceStatus.ASISTIO) {
            return "Asistió";
        }

        return "No asistió";
    }

    static String dayText(WeekDay day) {
        String name = day.name().toLowerCase();

        return name.substring(0, 1).toUpperCase() + name.substring(1);
    }
}
