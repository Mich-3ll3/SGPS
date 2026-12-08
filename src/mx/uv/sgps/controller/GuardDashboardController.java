package mx.uv.sgps.controller;

import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.GuardDetails;
import mx.uv.sgps.service.manager.GuardManager;
import mx.uv.sgps.utils.TextNormalizer;

/**
 *
 * @author brian
 */
public class GuardDashboardController {

    private final GuardManager manager = new GuardManager();

    private List<GuardDetails> allGuards;

    @FXML
    private VBox guardList;
    @FXML
    private TextField txtSearch;
    @FXML
    private Label lblCount;
    @FXML
    private TableView<GuardDetails> tblGuards;
    @FXML
    private TableColumn<GuardDetails, String> colEnrollment;
    @FXML
    private TableColumn<GuardDetails, String> colName;
    @FXML
    private TableColumn<GuardDetails, String> colCourse;
    @FXML
    private TableColumn<GuardDetails, String> colDate;
    @FXML
    private TableColumn<GuardDetails, String> colTime;
    @FXML
    private TableColumn<GuardDetails, String> colAttendance;

    @FXML
    private void initialize() {
        colEnrollment.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getEnrollmentNumber()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStudentName()));
        colCourse.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getCourseCode() + " - " + cell.getValue().getSubjectName()));
        colDate.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getGuard().getDate().toString()));
        colTime.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getGuard().getStartTime() + " - "
                + cell.getValue().getGuard().getEndTime()));
        colAttendance.setCellValueFactory(cell -> new SimpleStringProperty(
                AcademicDialogs.attendanceText(cell.getValue().getAttendanceStatus())));
        loadGuards();
    }

    @FXML
    private void handleSearch() {
        showGuards(true);
    }

    @FXML
    private void handleRegister() {
        AcademicDialogs.<GuardFormController>showModal(guardList,
                AcademicDialogs.Dialog.GUARD_REGISTER,
                controller -> controller.configure(manager, null));
        loadGuards();
    }

    @FXML
    private void handleEdit() {
        GuardDetails selected = tblGuards.getSelectionModel().getSelectedItem();

        if (selected == null) {
            AuthenticationAlerts.showWarning("Selecciona una guardia.");
            return;
        }

        int guardId = selected.getGuard().getId();

        AuthenticationTask.run(guardList, () -> manager.loadGuard(guardId), details -> {
            AcademicDialogs.<GuardFormController>showModal(guardList,
                    AcademicDialogs.Dialog.GUARD_EDIT,
                    controller -> controller.configure(manager, details));
            loadGuards();
        });
    }

    private void loadGuards() {
        AuthenticationTask.run(guardList, manager::findGuards, guards -> {
            allGuards = guards;
            showGuards(false);
        });
    }

    private void showGuards(boolean notifyEmpty) {
        String criterion = TextNormalizer.normalize(txtSearch.getText()).toLowerCase();
        List<GuardDetails> filtered = allGuards;

        if (!criterion.isEmpty()) {
            filtered = FXCollections.observableArrayList(allGuards).filtered(
                    details -> matches(details, criterion));
        }

        tblGuards.setItems(FXCollections.observableArrayList(filtered));
        lblCount.setText(filtered.size() + " registros");

        if (notifyEmpty && filtered.isEmpty()) {
            AuthenticationAlerts.showInformation("No se encontraron resultados");
        }
    }

    private boolean matches(GuardDetails details, String criterion) {
        String text = (details.getEnrollmentNumber() + " " + details.getStudentName() + " "
                + details.getCourseCode() + " " + details.getSubjectName()).toLowerCase();

        return text.contains(criterion);
    }
}
