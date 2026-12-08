package mx.uv.sgps.controller;

import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.StudentAreaSummary;
import mx.uv.sgps.service.manager.AreaAssignmentManager;
import mx.uv.sgps.service.manager.OperationContextManager;
import mx.uv.sgps.utils.TextNormalizer;

/**
 *
 * @author brian
 */
public class AreaAssignmentDashboardController {

    private static final String NO_AREA = "Sin área";
    private static final String ASSIGN = "Asignar";
    private static final String REASSIGN = "Reasignar";

    private final AreaAssignmentManager manager = new AreaAssignmentManager();

    @FXML
    private VBox assignmentList;
    @FXML
    private TextField txtSearch;
    @FXML
    private TextField txtComment;
    @FXML
    private Label lblCount;
    @FXML
    private Button btnSave;
    @FXML
    private ComboBox<Area> cmbArea;
    @FXML
    private TableView<StudentAreaSummary> tblStudents;
    @FXML
    private TableColumn<StudentAreaSummary, String> colEnrollment;
    @FXML
    private TableColumn<StudentAreaSummary, String> colName;
    @FXML
    private TableColumn<StudentAreaSummary, String> colArea;

    @FXML
    private void initialize() {
        colEnrollment.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStudent().getEnrollmentNumber()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(
                OperationContextManager.getFullName(cell.getValue().getStudent().getUser())));
        colArea.setCellValueFactory(cell -> new SimpleStringProperty(areaText(cell.getValue())));
        cmbArea.setConverter(AcademicConverters.of(
                area -> area.getCode() + " - " + area.getName()));
        tblStudents.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, current) -> updateActionText(current));
        loadAreas();
        handleSearch();
    }

    @FXML
    private void handleSearch() {
        String criterion = TextNormalizer.normalize(txtSearch.getText());

        AuthenticationTask.run(assignmentList, () -> manager.searchStudents(criterion),
                students -> showStudents(students, criterion));
    }

    @FXML
    private void handleSave() {
        StudentAreaSummary student = tblStudents.getSelectionModel().getSelectedItem();
        Area area = cmbArea.getValue();

        if (student == null || area == null) {
            AuthenticationAlerts.showWarning("Selecciona un estudiante y un área.");
            return;
        }

        boolean reassignment = student.getAreaId() != null;

        if (!AcademicDialogs.confirm("¿Deseas guardar la asignación al área "
                + area.getName() + "?")) {
            return;
        }

        int studentId = student.getStudent().getUserId();
        String comment = txtComment.getText();

        AuthenticationTask.run(assignmentList, () -> {
            if (reassignment) {
                manager.reassignArea(studentId, area.getId(), comment);
            } else {
                manager.assignArea(studentId, area.getId(), comment);
            }

            return Boolean.TRUE;
        }, saved -> {
            AuthenticationAlerts.showInformation("Asignación registrada correctamente.");
            txtComment.clear();
            handleSearch();
        });
    }

    private void loadAreas() {
        AuthenticationTask.run(assignmentList, manager::findActiveAreas,
                areas -> cmbArea.setItems(FXCollections.observableArrayList(areas)));
    }

    private void showStudents(List<StudentAreaSummary> students, String criterion) {
        tblStudents.setItems(FXCollections.observableArrayList(students));
        lblCount.setText(students.size() + " registros");

        if (students.isEmpty() && !criterion.isEmpty()) {
            AuthenticationAlerts.showInformation("No se encontraron resultados");
        }
    }

    private void updateActionText(StudentAreaSummary student) {
        if (student != null && student.getAreaId() != null) {
            btnSave.setText(REASSIGN);
        } else {
            btnSave.setText(ASSIGN);
        }
    }

    private String areaText(StudentAreaSummary summary) {
        if (summary.getAreaName() == null) {
            return NO_AREA;
        }

        return summary.getAreaName();
    }
}
