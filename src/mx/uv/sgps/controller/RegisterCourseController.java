package mx.uv.sgps.controller;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.WeekDay;
import mx.uv.sgps.model.validation.CourseValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.manager.CourseManager;
import mx.uv.sgps.utils.TextNormalizer;

public class RegisterCourseController {
    private CourseManager manager;
    private int subjectId;
    private final ObservableList<CourseSchedule> schedules = FXCollections.observableArrayList();

    @FXML private VBox form;
    @FXML private TextField txtSubjectCode;
    @FXML private TextField txtSubjectName;
    @FXML private TextField txtCourseCode;
    @FXML private TextField txtCapacity;
    @FXML private TextField txtPeriod;
    @FXML private DatePicker dpStart;
    @FXML private DatePicker dpEnd;
    @FXML private ComboBox<Area> cmbArea;
    @FXML private ComboBox<Tutor> cmbTutor;
    @FXML private ComboBox<WeekDay> cmbDay;
    @FXML private TextField txtStartTime;
    @FXML private TextField txtEndTime;
    @FXML private TableView<CourseSchedule> tblSchedules;
    @FXML private TableColumn<CourseSchedule, String> colDay;
    @FXML private TableColumn<CourseSchedule, String> colStart;
    @FXML private TableColumn<CourseSchedule, String> colEnd;
    @FXML private Button btnRegister;

    @FXML
    private void initialize() {
        cmbDay.setItems(FXCollections.observableArrayList(WeekDay.values()));
        setDisplay(cmbArea, area -> area.getCode() + " - " + area.getName());
        setDisplay(cmbTutor, tutor -> tutor.getPersonnelNumber() + " - " + fullName(tutor.getUser()));
        colDay.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDayOfWeek().name()));
        colStart.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStartTime().toString()));
        colEnd.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getEndTime().toString()));
        tblSchedules.setItems(schedules);
        // Keep date pickers non-editable so invalid typed text cannot leave stale dates.
        dpStart.setEditable(false);
        dpEnd.setEditable(false);
    }

    public void configure(CourseManager manager, CourseManager.CourseOptions options) {
        this.manager = manager;
        subjectId = options.getSubject().getId();
        txtSubjectCode.setText(options.getSubject().getCode());
        txtSubjectName.setText(options.getSubject().getName());
        applyOptions(options);
    }

    private void applyOptions(CourseManager.CourseOptions options) {
        cmbArea.setItems(FXCollections.observableArrayList(options.getAreas()));
        cmbTutor.setItems(FXCollections.observableArrayList(options.getTutors()));
        cmbArea.getSelectionModel().clearSelection();
        cmbTutor.getSelectionModel().clearSelection();
        boolean unavailable = options.getAreas().isEmpty() || options.getTutors().isEmpty();
        btnRegister.setDisable(unavailable);
        if (unavailable) {
            AuthenticationAlerts.showWarning("No hay áreas o tutores activos disponibles.");
        }
    }

    private <T> void setDisplay(ComboBox<T> combo, Function<T, String> formatter) {
        combo.setConverter(new StringConverter<T>() {
            @Override public String toString(T value) {
                if (value == null) { return ""; }
                return formatter.apply(value);
            }
            @Override public T fromString(String text) { return null; }
        });
    }

    private String fullName(User user) {
        return TextNormalizer.normalize(user.getFirstName() + " " + user.getPaternalSurname()
                + " " + TextNormalizer.normalize(user.getMaternalSurname()));
    }

    @FXML
    private void handleAddSchedule() {
        try {
            CourseSchedule block = new CourseSchedule();
            block.setDayOfWeek(cmbDay.getValue());
            block.setStartTime(LocalTime.parse(txtStartTime.getText().trim()));
            block.setEndTime(LocalTime.parse(txtEndTime.getText().trim()));
            List<CourseSchedule> proposed = new ArrayList<>(schedules);
            proposed.add(block);
            if (!CourseValidation.areValidSchedules(proposed)) {
                AuthenticationAlerts.showWarning("Verifica los horarios de impartición del curso");
                return;
            }
            schedules.add(block);
            txtStartTime.clear();
            txtEndTime.clear();
        } catch (DateTimeParseException exception) {
            AuthenticationAlerts.showWarning("Ingresa horas válidas en formato HH:mm (24 horas).");
        }
    }

    @FXML
    private void handleRemoveSchedule() {
        CourseSchedule selected = tblSchedules.getSelectionModel().getSelectedItem();
        if (selected != null) { schedules.remove(selected); }
    }

    @FXML
    private void handleRegister() {
        try {
            Course course = readCourse();
            String period = TextNormalizer.normalize(txtPeriod.getText());
            List<CourseSchedule> blocks = new ArrayList<>(schedules);
            AuthenticationTask.run(form, () -> {
                try {
                    manager.register(course, period, blocks);
                    return (CourseManager.UnavailableDependencyException) null;
                } catch (CourseManager.UnavailableDependencyException exception) {
                    return exception;
                }
            }, this::handleRegistrationResult);
        } catch (BusinessException exception) {
            AuthenticationAlerts.showWarning(exception.getMessage());
        }
    }

    private Course readCourse() throws BusinessException {
        Course course = new Course();
        course.setSubjectId(subjectId);
        course.setNrc(txtCourseCode.getText());
        course.setStartDate(dpStart.getValue());
        course.setEndDate(dpEnd.getValue());
        if (cmbArea.getValue() == null || cmbTutor.getValue() == null) {
            throw new BusinessException("Selecciona un área y un tutor.");
        }
        course.setAreaId(cmbArea.getValue().getId());
        course.setTutorId(cmbTutor.getValue().getUserId());
        try {
            course.setCapacity(Integer.parseInt(txtCapacity.getText().trim()));
        } catch (NumberFormatException exception) {
            throw new BusinessException("El cupo debe ser un número entero mayor que cero.");
        }
        return course;
    }

    private void handleRegistrationResult(CourseManager.UnavailableDependencyException exception) {
        if (exception == null) {
            AuthenticationAlerts.showInformation("Registro Exitoso");
            clearForm();
            return;
        }
        AuthenticationAlerts.showWarning(exception.getMessage());
        if (exception.isSubjectUnavailable()) {
            close();
            return;
        }
        refreshOptions();
    }

    private void refreshOptions() {
        AuthenticationTask.run(form, () -> {
            try {
                return manager.loadOptions(subjectId);
            } catch (CourseManager.UnavailableDependencyException exception) {
                return null;
            }
        }, options -> {
            if (options == null) {
                AuthenticationAlerts.showWarning("La materia ya no está disponible.");
                close();
            } else {
                applyOptions(options);
            }
        });
    }

    @FXML
    private void handleCancel() {
        clearForm();
        AuthenticationAlerts.showInformation("Registro Cancelado");
        close();
    }

    private void clearForm() {
        txtCourseCode.clear();
        txtCapacity.clear();
        txtPeriod.clear();
        dpStart.setValue(null);
        dpEnd.setValue(null);
        cmbArea.getSelectionModel().clearSelection();
        cmbTutor.getSelectionModel().clearSelection();
        cmbDay.getSelectionModel().clearSelection();
        txtStartTime.clear();
        txtEndTime.clear();
        schedules.clear();
    }

    public boolean isBusy() { return form.isDisabled(); }

    private void close() { ((Stage) form.getScene().getWindow()).close(); }
}
