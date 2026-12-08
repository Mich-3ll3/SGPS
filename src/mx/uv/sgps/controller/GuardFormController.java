package mx.uv.sgps.controller;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.stream.Collectors;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.Guard;
import mx.uv.sgps.model.pojo.GuardDetails;
import mx.uv.sgps.service.manager.GuardManager;
import mx.uv.sgps.service.manager.GuardManager.GuardCourseData;

/**
 *
 * @author brian
 */
public class GuardFormController {

    private GuardManager manager = new GuardManager();
    private GuardDetails editing;

    @FXML
    private VBox form;
    @FXML
    private Label lblTitle;
    @FXML
    private Label lblSchedule;
    @FXML
    private ComboBox<Area> cmbArea;
    @FXML
    private ComboBox<CourseDetails> cmbCourse;
    @FXML
    private ComboBox<EnrollmentDetails> cmbStudent;
    @FXML
    private DatePicker dpDate;
    @FXML
    private TextField txtStart;
    @FXML
    private TextField txtEnd;
    @FXML
    private Button btnSave;

    void configure(GuardManager manager, GuardDetails details) {
        this.manager = manager;
        this.editing = details;

        if (details != null) {
            lblTitle.setText("Modificar guardia");
            btnSave.setText("Guardar cambios");
            fillEditingData(details);
        }

        loadAreas();
    }

    @FXML
    private void initialize() {
        cmbArea.setConverter(AcademicConverters.area());
        cmbCourse.setConverter(AcademicConverters.course());
        cmbStudent.setConverter(AcademicConverters.of(student ->
                student.getEnrollmentNumber() + " - " + student.getStudentName()));
        cmbArea.valueProperty().addListener((observable, previous, current) -> loadCourses());
        cmbCourse.valueProperty().addListener(
                (observable, previous, current) -> loadCourseData());
    }

    @FXML
    private void handleSave() {
        EnrollmentDetails student = cmbStudent.getValue();

        if (student == null || dpDate.getValue() == null) {
            AuthenticationAlerts.showWarning("Completa los datos obligatorios de la guardia.");
            return;
        }

        Guard guard;

        try {
            guard = new Guard(student.getEnrollment().getId(), dpDate.getValue(),
                    LocalTime.parse(txtStart.getText().trim()));
            guard.setEndTime(LocalTime.parse(txtEnd.getText().trim()));
        } catch (DateTimeParseException exception) {
            AuthenticationAlerts.showWarning("Las horas deben capturarse con formato HH:mm.");
            return;
        }

        if (editing != null) {
            guard.setId(editing.getGuard().getId());
        }

        AuthenticationTask.run(form, () -> persist(guard), saved -> {
            AuthenticationAlerts.showInformation("Guardia guardada correctamente.");
            close();
        });
    }

    @FXML
    private void handleCancel() {
        close();
    }

    private Boolean persist(Guard guard) throws Exception {
        if (editing == null) {
            manager.registerGuard(guard);
        } else {
            manager.updateGuard(guard);
        }

        return Boolean.TRUE;
    }

    private void fillEditingData(GuardDetails details) {
        dpDate.setValue(details.getGuard().getDate());
        txtStart.setText(details.getGuard().getStartTime().toString());
        txtEnd.setText(details.getGuard().getEndTime().toString());
        cmbArea.setDisable(true);
        cmbCourse.setDisable(true);
        cmbStudent.setDisable(true);
    }

    private void loadAreas() {
        AuthenticationTask.run(form, manager::findAreas, areas -> {
            cmbArea.setItems(FXCollections.observableArrayList(areas));

            if (editing != null) {
                selectEditingArea();
            }
        });
    }

    private void selectEditingArea() {
        for (Area area : cmbArea.getItems()) {
            if (area.getName().equals(editing.getAreaName())) {
                cmbArea.setValue(area);
            }
        }
    }

    private void loadCourses() {
        Area area = cmbArea.getValue();

        if (area == null) {
            return;
        }

        AuthenticationTask.run(form, () -> manager.findCourses(area.getId()), courses -> {
            cmbCourse.setItems(FXCollections.observableArrayList(courses));

            if (editing != null) {
                selectEditingCourse();
            }
        });
    }

    private void selectEditingCourse() {
        for (CourseDetails details : cmbCourse.getItems()) {
            if (details.getCourse().getId() == editing.getGuard().getCourseId()) {
                cmbCourse.setValue(details);
            }
        }
    }

    private void loadCourseData() {
        CourseDetails course = cmbCourse.getValue();

        if (course == null) {
            return;
        }

        AuthenticationTask.run(form, () -> manager.loadCourseData(course.getCourse().getId()),
                this::showCourseData);
    }

    private void showCourseData(GuardCourseData data) {
        cmbStudent.setItems(FXCollections.observableArrayList(data.getStudents()));
        lblSchedule.setText("Horario del curso: " + data.getSchedules().stream()
                .map(block -> AcademicDialogs.dayText(block.getDayOfWeek()) + " "
                        + block.getStartTime() + "-" + block.getEndTime())
                .collect(Collectors.joining(", ")));

        if (editing != null) {
            for (EnrollmentDetails student : data.getStudents()) {
                if (student.getEnrollment().getId() == editing.getGuard().getEnrollmentId()) {
                    cmbStudent.setValue(student);
                }
            }
        }
    }

    private void close() {
        ((Stage) form.getScene().getWindow()).close();
    }
}
