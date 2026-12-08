package mx.uv.sgps.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.AttendanceStatus;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.GuardDetails;
import mx.uv.sgps.service.manager.AttendanceManager;

/**
 *
 * @author brian
 */
public class AttendanceDashboardController {

    private static final String ATTENDED = "Asistió";
    private static final String ABSENT = "No asistió";

    private final AttendanceManager manager = new AttendanceManager();
    private final Map<Integer, AttendanceStatus> choices = new HashMap<>();

    @FXML
    private VBox attendanceList;
    @FXML
    private ComboBox<CourseDetails> cmbCourse;
    @FXML
    private DatePicker dpDate;
    @FXML
    private Label lblCount;
    @FXML
    private TableView<GuardDetails> tblGuards;
    @FXML
    private TableColumn<GuardDetails, String> colEnrollment;
    @FXML
    private TableColumn<GuardDetails, String> colName;
    @FXML
    private TableColumn<GuardDetails, String> colSchedule;
    @FXML
    private TableColumn<GuardDetails, String> colRegistered;
    @FXML
    private TableColumn<GuardDetails, String> colChoice;

    @FXML
    private void initialize() {
        dpDate.setValue(LocalDate.now());
        colEnrollment.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getEnrollmentNumber()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStudentName()));
        colSchedule.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getGuard().getStartTime() + " - "
                + cell.getValue().getGuard().getEndTime()));
        colRegistered.setCellValueFactory(cell -> new SimpleStringProperty(
                AcademicDialogs.attendanceText(cell.getValue().getAttendanceStatus())));
        configureChoiceColumn();
        cmbCourse.setConverter(AcademicConverters.course());
        AuthenticationTask.run(attendanceList, manager::findCourses,
                courses -> cmbCourse.setItems(FXCollections.observableArrayList(courses)));
    }

    @FXML
    private void handleSearch() {
        CourseDetails course = cmbCourse.getValue();
        LocalDate date = dpDate.getValue();

        if (course == null || date == null) {
            AuthenticationAlerts.showWarning("Selecciona un curso y una fecha.");
            return;
        }

        AuthenticationTask.run(attendanceList,
                () -> manager.findGuards(course.getCourse().getId(), date), this::showGuards);
    }

    @FXML
    private void handleSave() {
        CourseDetails course = cmbCourse.getValue();
        LocalDate date = dpDate.getValue();

        if (course == null || date == null || choices.isEmpty()) {
            AuthenticationAlerts.showWarning("Elige la asistencia de al menos un estudiante.");
            return;
        }

        Map<Integer, AttendanceStatus> statuses = new HashMap<>(choices);

        AuthenticationTask.run(attendanceList, () -> {
            manager.registerAttendance(course.getCourse().getId(), date, statuses);

            return Boolean.TRUE;
        }, saved -> {
            AuthenticationAlerts.showInformation("Asistencia registrada correctamente.");
            handleSearch();
        });
    }

    private void configureChoiceColumn() {
        colChoice.setEditable(true);
        colChoice.setCellFactory(column -> new ComboBoxTableCell<GuardDetails, String>(
                ATTENDED, ABSENT) {
            @Override
            public void startEdit() {
                GuardDetails details = (GuardDetails) getTableRow().getItem();

                if (details != null && details.getAttendanceStatus() == null) {
                    super.startEdit();
                }
            }
        });
        colChoice.setCellValueFactory(cell -> new SimpleStringProperty(
                choiceText(cell.getValue())));
        colChoice.setOnEditCommit(event -> {
            AttendanceStatus status = AttendanceStatus.NO_ASISTIO;

            if (ATTENDED.equals(event.getNewValue())) {
                status = AttendanceStatus.ASISTIO;
            }

            choices.put(event.getRowValue().getGuard().getId(), status);
            tblGuards.refresh();
        });
    }

    private void showGuards(List<GuardDetails> guards) {
        choices.clear();
        tblGuards.setItems(FXCollections.observableArrayList(guards));
        lblCount.setText(guards.size() + " registros");

        if (guards.isEmpty()) {
            AuthenticationAlerts.showInformation(
                    "No hay guardias programadas para el curso en la fecha seleccionada.");
        }
    }

    private String choiceText(GuardDetails details) {
        AttendanceStatus status = choices.get(details.getGuard().getId());

        if (status == null) {
            return "";
        }

        return AcademicDialogs.attendanceText(status);
    }
}
