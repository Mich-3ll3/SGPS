package mx.uv.sgps.controller;

import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.EnrollmentStatus;
import mx.uv.sgps.model.pojo.GradeResult;
import mx.uv.sgps.service.manager.GradeManager;

/**
 *
 * @author brian
 */
public class GradeDashboardController {

    private final GradeManager manager = new GradeManager();

    @FXML
    private VBox gradeList;
    @FXML
    private ComboBox<CourseDetails> cmbCourse;
    @FXML
    private Label lblCount;
    @FXML
    private TextField txtGrade;
    @FXML
    private TableView<EnrollmentDetails> tblStudents;
    @FXML
    private TableColumn<EnrollmentDetails, String> colEnrollment;
    @FXML
    private TableColumn<EnrollmentDetails, String> colName;
    @FXML
    private TableColumn<EnrollmentDetails, String> colGrade;
    @FXML
    private TableColumn<EnrollmentDetails, String> colStatus;

    @FXML
    private void initialize() {
        colEnrollment.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getEnrollmentNumber()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStudentName()));
        colGrade.setCellValueFactory(cell -> new SimpleStringProperty(
                gradeText(cell.getValue())));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                statusText(cell.getValue().getEnrollment().getStatus())));
        cmbCourse.setConverter(AcademicConverters.course());
        cmbCourse.valueProperty().addListener(
                (observable, previous, current) -> loadStudents(current));
        AuthenticationTask.run(gradeList, manager::findCourses,
                courses -> cmbCourse.setItems(FXCollections.observableArrayList(courses)));
    }

    @FXML
    private void handleSave() {
        EnrollmentDetails student = tblStudents.getSelectionModel().getSelectedItem();

        if (student == null) {
            AuthenticationAlerts.showWarning("Selecciona un estudiante.");
            return;
        }

        int enrollmentId = student.getEnrollment().getId();
        String grade = txtGrade.getText();

        AuthenticationTask.run(gradeList, () -> manager.saveGrade(enrollmentId, grade),
                this::showResult);
    }

    private void showResult(GradeResult result) {
        if (result.isDefinitive()) {
            AuthenticationAlerts.showInformation("Calificación guardada. Resultado: "
                    + statusText(result.getStatus()) + " (asistencia "
                    + result.getAttendancePercentage() + "%).");
        } else {
            AuthenticationAlerts.showInformation("Calificación guardada. El estudiante "
                    + "tiene guardias pendientes de asistencia; permanece en curso.");
        }

        txtGrade.clear();
        loadStudents(cmbCourse.getValue());
    }

    private void loadStudents(CourseDetails course) {
        if (course == null) {
            return;
        }

        AuthenticationTask.run(gradeList,
                () -> manager.findStudents(course.getCourse().getId()), this::showStudents);
    }

    private void showStudents(List<EnrollmentDetails> students) {
        tblStudents.setItems(FXCollections.observableArrayList(students));
        lblCount.setText(students.size() + " registros");
    }

    private String gradeText(EnrollmentDetails details) {
        if (details.getEnrollment().getGrade() == null) {
            return "Sin calificar";
        }

        return details.getEnrollment().getGrade().toPlainString();
    }

    private String statusText(EnrollmentStatus status) {
        switch (status) {
            case APROBADO:
                return "Aprobado";
            case NO_APROBADO:
                return "No aprobado";
            default:
                return "En curso";
        }
    }
}
