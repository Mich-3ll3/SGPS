package mx.uv.sgps.controller;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.WeekDay;
import mx.uv.sgps.service.manager.CourseUpdateManager;
import mx.uv.sgps.service.manager.CourseUpdateManager.CourseUpdateData;

/**
 *
 * @author brian
 */
public class UpdateCourseFormController {

    private CourseUpdateManager manager = new CourseUpdateManager();
    private Course course;

    @FXML
    private VBox form;
    @FXML
    private Label lblCourse;
    @FXML
    private TextField txtCapacity;
    @FXML
    private DatePicker dpStart;
    @FXML
    private DatePicker dpEnd;
    @FXML
    private ComboBox<Area> cmbArea;
    @FXML
    private ComboBox<Tutor> cmbTutor;
    @FXML
    private ComboBox<WeekDay> cmbDay;
    @FXML
    private TextField txtStart;
    @FXML
    private TextField txtEnd;
    @FXML
    private TableView<CourseSchedule> tblSchedules;
    @FXML
    private TableColumn<CourseSchedule, String> colDay;
    @FXML
    private TableColumn<CourseSchedule, String> colStart;
    @FXML
    private TableColumn<CourseSchedule, String> colEnd;

    void configure(CourseUpdateManager manager, CourseUpdateData data) {
        this.manager = manager;
        this.course = data.getDetails().getCourse();

        lblCourse.setText("NRC " + course.getNrc() + " - " + data.getDetails().getSubjectName());
        txtCapacity.setText(String.valueOf(course.getCapacity()));
        dpStart.setValue(course.getStartDate());
        dpEnd.setValue(course.getEndDate());
        cmbArea.setItems(FXCollections.observableArrayList(data.getAreas()));
        cmbTutor.setItems(FXCollections.observableArrayList(data.getTutors()));
        selectCurrentArea(data.getAreas());
        selectCurrentTutor(data.getTutors());
        tblSchedules.setItems(FXCollections.observableArrayList(data.getSchedules()));
    }

    @FXML
    private void initialize() {
        cmbDay.setItems(FXCollections.observableArrayList(WeekDay.values()));
        cmbDay.setConverter(AcademicConverters.day());
        cmbArea.setConverter(AcademicConverters.area());
        cmbTutor.setConverter(AcademicConverters.tutor());
        colDay.setCellValueFactory(cell -> new SimpleStringProperty(
                AcademicDialogs.dayText(cell.getValue().getDayOfWeek())));
        colStart.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStartTime().toString()));
        colEnd.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getEndTime().toString()));
    }

    @FXML
    private void handleAddBlock() {
        if (cmbDay.getValue() == null) {
            AuthenticationAlerts.showWarning("Selecciona el día del bloque.");
            return;
        }

        try {
            CourseSchedule block = new CourseSchedule(course.getId(),
                    LocalTime.parse(txtStart.getText().trim()),
                    LocalTime.parse(txtEnd.getText().trim()));

            block.setDayOfWeek(cmbDay.getValue());
            block.setStatus(RecordStatus.ACTIVO);
            tblSchedules.getItems().add(block);
            txtStart.clear();
            txtEnd.clear();
        } catch (DateTimeParseException exception) {
            AuthenticationAlerts.showWarning("Las horas deben capturarse con formato HH:mm.");
        }
    }

    @FXML
    private void handleRemoveBlock() {
        CourseSchedule selected = tblSchedules.getSelectionModel().getSelectedItem();

        if (selected == null) {
            AuthenticationAlerts.showWarning("Selecciona el bloque que deseas quitar.");
            return;
        }

        tblSchedules.getItems().remove(selected);
    }

    @FXML
    private void handleSave() {
        int capacity;

        try {
            capacity = Integer.parseInt(txtCapacity.getText().trim());
        } catch (NumberFormatException exception) {
            AuthenticationAlerts.showWarning("El cupo debe ser un número entero.");
            return;
        }

        if (cmbArea.getValue() == null || cmbTutor.getValue() == null) {
            AuthenticationAlerts.showWarning("Completa los datos obligatorios del curso.");
            return;
        }

        course.setCapacity(capacity);
        course.setStartDate(dpStart.getValue());
        course.setEndDate(dpEnd.getValue());
        course.setAreaId(cmbArea.getValue().getId());
        course.setTutorId(cmbTutor.getValue().getUserId());

        List<CourseSchedule> blocks = new ArrayList<>(tblSchedules.getItems());

        AuthenticationTask.run(form, () -> {
            manager.updateCourse(course, blocks);

            return Boolean.TRUE;
        }, saved -> {
            AuthenticationAlerts.showInformation("El curso se actualizó correctamente.");
            close();
        });
    }

    @FXML
    private void handleCancel() {
        close();
    }

    private void selectCurrentArea(List<Area> areas) {
        for (Area area : areas) {
            if (area.getId() == course.getAreaId()) {
                cmbArea.setValue(area);
            }
        }
    }

    private void selectCurrentTutor(List<Tutor> tutors) {
        for (Tutor tutor : tutors) {
            if (tutor.getUserId() == course.getTutorId()) {
                cmbTutor.setValue(tutor);
            }
        }
    }

    private void close() {
        ((Stage) form.getScene().getWindow()).close();
    }
}
