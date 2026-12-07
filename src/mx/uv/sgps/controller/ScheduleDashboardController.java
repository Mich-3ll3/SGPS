package mx.uv.sgps.controller;

import java.io.File;
import java.util.List;
import java.util.stream.Collectors;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.ScheduleEntry;
import mx.uv.sgps.model.pojo.SessionType;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.service.manager.ScheduleManager;
import mx.uv.sgps.service.manager.UserSessionManager;

/**
 *
 * @author brian
 */
public class ScheduleDashboardController {

    private final ScheduleManager manager = new ScheduleManager();

    @FXML
    private VBox scheduleList;
    @FXML
    private Button btnStudents;
    @FXML
    private Label lblCount;
    @FXML
    private TableView<ScheduleEntry> tblSchedule;
    @FXML
    private TableColumn<ScheduleEntry, String> colType;
    @FXML
    private TableColumn<ScheduleEntry, String> colDay;
    @FXML
    private TableColumn<ScheduleEntry, String> colDate;
    @FXML
    private TableColumn<ScheduleEntry, String> colTime;
    @FXML
    private TableColumn<ScheduleEntry, String> colCourse;
    @FXML
    private TableColumn<ScheduleEntry, String> colSubject;
    @FXML
    private TableColumn<ScheduleEntry, String> colArea;
    @FXML
    private TableColumn<ScheduleEntry, String> colPerson;

    @FXML
    private void initialize() {
        User session = UserSessionManager.getCurrentUser();
        boolean student = session != null && session.getRole() == UserRole.ESTUDIANTE;

        btnStudents.setVisible(!student);
        btnStudents.setManaged(!student);
        configureColumns();
        AuthenticationTask.run(scheduleList, manager::findSchedule, this::showSchedule);
    }

    @FXML
    private void handleShowStudents() {
        ScheduleEntry entry = tblSchedule.getSelectionModel().getSelectedItem();

        if (entry == null) {
            AuthenticationAlerts.showWarning("Selecciona un curso del horario.");
            return;
        }

        AuthenticationTask.run(scheduleList,
                () -> manager.findEnrolledStudents(entry.getCourseId()),
                students -> showStudents(entry, students));
    }

    @FXML
    private void handleExport() {
        FileChooser chooser = new FileChooser();

        chooser.setTitle("Guardar horario");
        chooser.setInitialFileName("horario-sgps.pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));

        File destination = chooser.showSaveDialog(scheduleList.getScene().getWindow());

        if (destination == null) {
            return;
        }

        AuthenticationTask.run(scheduleList, () -> {
            manager.exportSchedule(destination);

            return Boolean.TRUE;
        }, exported -> AuthenticationAlerts.showInformation(
                "El horario se descargó correctamente."));
    }

    private void configureColumns() {
        colType.setCellValueFactory(cell -> new SimpleStringProperty(
                typeText(cell.getValue().getType())));
        colDay.setCellValueFactory(cell -> new SimpleStringProperty(
                AcademicDialogs.dayText(cell.getValue().getDayOfWeek())));
        colDate.setCellValueFactory(cell -> new SimpleStringProperty(
                dateText(cell.getValue())));
        colTime.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStartTime() + " - " + cell.getValue().getEndTime()));
        colCourse.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getCourseCode()));
        colSubject.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getSubjectName()));
        colArea.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getAreaName()));
        colPerson.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getTutorName()));
    }

    private void showSchedule(List<ScheduleEntry> entries) {
        tblSchedule.setItems(FXCollections.observableArrayList(entries));
        lblCount.setText(entries.size() + " registros");
    }

    private void showStudents(ScheduleEntry entry, List<EnrollmentDetails> students) {
        String content = students.stream()
                .map(student -> student.getEnrollmentNumber() + "  " + student.getStudentName())
                .collect(Collectors.joining("\n"));
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        TextArea area = new TextArea(content);

        area.setEditable(false);
        alert.setTitle("SGPS");
        alert.setHeaderText("Inscritos en " + entry.getCourseCode() + " - "
                + entry.getSubjectName());

        if (students.isEmpty()) {
            area.setText("No hay estudiantes inscritos.");
        }

        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    private String typeText(SessionType type) {
        if (type == SessionType.GUARDIA) {
            return "Guardia";
        }

        return "Clase";
    }

    private String dateText(ScheduleEntry entry) {
        if (entry.getDate() == null) {
            return "";
        }

        return entry.getDate().toString();
    }
}
