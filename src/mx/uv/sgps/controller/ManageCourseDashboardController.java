package mx.uv.sgps.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.service.manager.CourseUpdateManager;
import mx.uv.sgps.utils.TextNormalizer;

/**
 *
 * @author brian
 */
public class ManageCourseDashboardController {

    private static final String ALL_STATES = "Todos los estados";
    private static final String ACTIVE = "Activo";
    private static final String INACTIVE = "Inactivo";

    private final CourseUpdateManager manager = new CourseUpdateManager();
    private final Area allAreas = new Area("", "Todas las áreas", "");

    @FXML
    private VBox courseList;
    @FXML
    private TextField txtSearch;
    @FXML
    private ComboBox<String> cmbStatus;
    @FXML
    private ComboBox<Area> cmbArea;
    @FXML
    private Label lblCount;
    @FXML
    private TableView<CourseDetails> tblCourses;
    @FXML
    private TableColumn<CourseDetails, String> colNrc;
    @FXML
    private TableColumn<CourseDetails, String> colSubject;
    @FXML
    private TableColumn<CourseDetails, String> colArea;
    @FXML
    private TableColumn<CourseDetails, String> colTutor;
    @FXML
    private TableColumn<CourseDetails, String> colPeriod;
    @FXML
    private TableColumn<CourseDetails, String> colCapacity;
    @FXML
    private TableColumn<CourseDetails, String> colStatus;

    @FXML
    private void initialize() {
        configureColumns();
        cmbStatus.setItems(FXCollections.observableArrayList(ALL_STATES, ACTIVE, INACTIVE));
        cmbStatus.setValue(ALL_STATES);
        cmbArea.setConverter(AcademicConverters.area());
        cmbArea.setItems(FXCollections.observableArrayList(allAreas));
        cmbArea.setValue(allAreas);
        AuthenticationTask.run(courseList, manager::findActiveAreas, areas -> {
            List<Area> options = new ArrayList<>();

            options.add(allAreas);
            options.addAll(areas);
            cmbArea.setItems(FXCollections.observableArrayList(options));
            cmbArea.setValue(allAreas);
        });
        search(false);
    }

    @FXML
    private void handleSearch() {
        search(true);
    }

    @FXML
    private void handleEdit() {
        CourseDetails selected = tblCourses.getSelectionModel().getSelectedItem();

        if (selected == null) {
            AuthenticationAlerts.showWarning("Selecciona un curso.");
            return;
        }

        int courseId = selected.getCourse().getId();

        AuthenticationTask.run(courseList, () -> manager.loadCourse(courseId), data -> {
            AcademicDialogs.<UpdateCourseFormController>showModal(courseList,
                    AcademicDialogs.Dialog.COURSE_EDIT,
                    controller -> controller.configure(manager, data));
            search(false);
        });
    }

    @FXML
    private void handleChangeStatus() {
        CourseDetails selected = tblCourses.getSelectionModel().getSelectedItem();

        if (selected == null) {
            AuthenticationAlerts.showWarning("Selecciona un curso.");
            return;
        }

        RecordStatus newStatus = RecordStatus.INACTIVO;

        if (selected.getCourse().getStatus() == RecordStatus.INACTIVO) {
            newStatus = RecordStatus.ACTIVO;
        }

        RecordStatus target = newStatus;

        if (!AcademicDialogs.confirm("¿Deseas cambiar el estado del curso a "
                + AcademicDialogs.statusText(target) + "?")) {
            return;
        }

        int courseId = selected.getCourse().getId();

        AuthenticationTask.run(courseList, () -> {
            manager.changeStatus(courseId, target);

            return Boolean.TRUE;
        }, changed -> {
            AuthenticationAlerts.showInformation("El estado del curso se actualizó.");
            search(false);
        });
    }

    private void search(boolean notifyEmpty) {
        String criterion = TextNormalizer.normalize(txtSearch.getText());
        Optional<RecordStatus> status = statusFilter();
        Area area = cmbArea.getValue();
        int areaId = 0;

        if (area != null && area != allAreas) {
            areaId = area.getId();
        }

        int selectedArea = areaId;

        AuthenticationTask.run(courseList,
                () -> manager.search(criterion, status, selectedArea), courses -> {
                    tblCourses.setItems(FXCollections.observableArrayList(courses));
                    lblCount.setText(courses.size() + " registros");

                    if (notifyEmpty && courses.isEmpty()) {
                        AuthenticationAlerts.showInformation("No se encontraron resultados");
                    }
                });
    }

    private Optional<RecordStatus> statusFilter() {
        if (ACTIVE.equals(cmbStatus.getValue())) {
            return Optional.of(RecordStatus.ACTIVO);
        }

        if (INACTIVE.equals(cmbStatus.getValue())) {
            return Optional.of(RecordStatus.INACTIVO);
        }

        return Optional.empty();
    }

    private void configureColumns() {
        colNrc.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getCourse().getNrc()));
        colSubject.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getSubjectName()));
        colArea.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getAreaName()));
        colTutor.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getTutorName()));
        colPeriod.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getPeriodCode()));
        colCapacity.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getEnrolledCount() + "/"
                + cell.getValue().getCourse().getCapacity()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                AcademicDialogs.statusText(cell.getValue().getCourse().getStatus())));
    }
}
