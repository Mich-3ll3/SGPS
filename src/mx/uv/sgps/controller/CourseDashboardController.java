package mx.uv.sgps.controller;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import mx.uv.sgps.model.pojo.EducationalExperience;
import mx.uv.sgps.service.manager.CourseManager;

public class CourseDashboardController {
    private static final Logger LOGGER = Logger.getLogger(CourseDashboardController.class.getName());
    private static final String REGISTER_VIEW = "/mx/uv/sgps/view/fxml/GUIRegisterCourse.fxml";
    private final CourseManager manager = new CourseManager();

    @FXML private VBox courseCatalog;
    @FXML private TableView<EducationalExperience> tblSubjects;
    @FXML private TableColumn<EducationalExperience, String> colCode;
    @FXML private TableColumn<EducationalExperience, String> colName;
    @FXML private TableColumn<EducationalExperience, String> colDescription;
    @FXML private Label lblCount;
    @FXML private Button btnOffer;

    @FXML
    private void initialize() {
        colCode.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCode()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        colDescription.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDescription()));
        btnOffer.disableProperty().bind(tblSubjects.getSelectionModel().selectedItemProperty().isNull());
        handleRefresh();
    }

    @FXML
    private void handleRefresh() {
        AuthenticationTask.run(courseCatalog, manager::findSubjects, this::showSubjects);
    }

    private void showSubjects(List<EducationalExperience> subjects) {
        tblSubjects.setItems(FXCollections.observableArrayList(subjects));
        lblCount.setText(subjects.size() + " materias activas");
    }

    @FXML
    private void handleOffer() {
        EducationalExperience subject = tblSubjects.getSelectionModel().getSelectedItem();
        if (subject != null) {
            AuthenticationTask.run(courseCatalog, () -> {
                try {
                    return manager.loadOptions(subject.getId());
                } catch (CourseManager.UnavailableDependencyException exception) {
                    return null;
                }
            }, options -> {
                if (options == null) {
                    AuthenticationAlerts.showWarning("La materia ya no está disponible.");
                    handleRefresh();
                } else {
                    showRegister(options);
                }
            });
        }
    }

    private void showRegister(CourseManager.CourseOptions options) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(REGISTER_VIEW));
            Parent view = loader.load();
            Stage dialog = new Stage();
            dialog.initOwner(courseCatalog.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("SGPS - Registrar curso");
            dialog.setScene(new Scene(view, 900, 690));
            RegisterCourseController controller = loader.getController();
            controller.configure(manager, options);
            dialog.setOnCloseRequest(event -> {
                if (controller.isBusy()) { event.consume(); }
            });
            dialog.showAndWait();
            handleRefresh();
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el formulario de curso.", exception);
            AuthenticationAlerts.showError("No se pudo abrir el formulario.");
        }
    }
}
