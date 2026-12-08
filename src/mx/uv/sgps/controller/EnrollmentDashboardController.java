package mx.uv.sgps.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.service.manager.EnrollmentManager;
import mx.uv.sgps.service.manager.EnrollmentManager.CourseOffer;
import mx.uv.sgps.service.manager.EnrollmentManager.CourseOfferData;

/**
 *
 * @author brian
 */
public class EnrollmentDashboardController {

    private final EnrollmentManager manager = new EnrollmentManager();
    private final Map<Integer, BooleanProperty> selection = new HashMap<>();

    @FXML
    private VBox enrollmentList;
    @FXML
    private Label lblArea;
    @FXML
    private Label lblCount;
    @FXML
    private TableView<CourseOffer> tblCourses;
    @FXML
    private TableColumn<CourseOffer, Boolean> colSelect;
    @FXML
    private TableColumn<CourseOffer, String> colNrc;
    @FXML
    private TableColumn<CourseOffer, String> colSubject;
    @FXML
    private TableColumn<CourseOffer, String> colTutor;
    @FXML
    private TableColumn<CourseOffer, String> colPeriod;
    @FXML
    private TableColumn<CourseOffer, String> colSchedule;
    @FXML
    private TableColumn<CourseOffer, String> colCapacity;
    @FXML
    private TableColumn<CourseOffer, String> colState;

    @FXML
    private void initialize() {
        tblCourses.setEditable(true);
        colSelect.setEditable(true);
        colSelect.setCellFactory(CheckBoxTableCell.forTableColumn(colSelect));
        colSelect.setCellValueFactory(cell -> selectionFor(cell.getValue()));
        colNrc.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getDetails().getCourse().getNrc()));
        colSubject.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getDetails().getSubjectName()));
        colTutor.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getDetails().getTutorName()));
        colPeriod.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getDetails().getPeriodCode()));
        colSchedule.setCellValueFactory(cell -> new SimpleStringProperty(
                scheduleText(cell.getValue().getSchedules())));
        colCapacity.setCellValueFactory(cell -> new SimpleStringProperty(capacityText(
                cell.getValue())));
        colState.setCellValueFactory(cell -> new SimpleStringProperty(stateText(
                cell.getValue())));
        loadOffer();
    }

    @FXML
    private void handleEnroll() {
        List<Integer> courseIds = new ArrayList<>();

        for (Map.Entry<Integer, BooleanProperty> entry : selection.entrySet()) {
            if (entry.getValue().get()) {
                courseIds.add(entry.getKey());
            }
        }

        if (courseIds.isEmpty()) {
            AuthenticationAlerts.showWarning("Selecciona al menos un curso para inscribirte.");
            return;
        }

        if (!AcademicDialogs.confirm("¿Deseas inscribirte en los cursos seleccionados?")) {
            return;
        }

        AuthenticationTask.run(enrollmentList, () -> {
            manager.enroll(courseIds);

            return Boolean.TRUE;
        }, enrolled -> {
            AuthenticationAlerts.showInformation("Inscripción realizada correctamente.");
            loadOffer();
        });
    }

    private void loadOffer() {
        AuthenticationTask.run(enrollmentList, manager::loadOffer, this::showOffer);
    }

    private void showOffer(CourseOfferData data) {
        selection.clear();
        lblArea.setText("Área asignada: " + data.getArea().getName());
        tblCourses.setItems(FXCollections.observableArrayList(data.getOffers()));
        lblCount.setText(data.getOffers().size() + " registros");
    }

    private BooleanProperty selectionFor(CourseOffer offer) {
        int courseId = offer.getDetails().getCourse().getId();
        BooleanProperty property = selection.get(courseId);

        if (property == null) {
            property = new SimpleBooleanProperty(false);
            selection.put(courseId, property);
        }

        return property;
    }

    private String scheduleText(List<CourseSchedule> schedules) {
        return schedules.stream()
                .map(block -> AcademicDialogs.dayText(block.getDayOfWeek()) + " "
                        + block.getStartTime() + "-" + block.getEndTime())
                .collect(Collectors.joining(", "));
    }

    private String capacityText(CourseOffer offer) {
        return offer.getDetails().getEnrolledCount() + "/"
                + offer.getDetails().getCourse().getCapacity();
    }

    private String stateText(CourseOffer offer) {
        if (offer.isEnrolled()) {
            return "Inscrito";
        }

        return "Disponible";
    }
}
