package mx.uv.sgps.controller;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.service.manager.AccountAccessManager;
import mx.uv.sgps.service.manager.StudentManager;
import mx.uv.sgps.service.manager.UserSessionManager;
import mx.uv.sgps.utils.TextNormalizer;

public class AdministrativeStaffDashboardController {
    private static final Logger LOGGER =
            Logger.getLogger(AdministrativeStaffDashboardController.class.getName());
    private static final String VIEW_PATH = "/mx/uv/sgps/view/fxml/";
    private static final String ALL_STATES = "Todos los estados";

    private final StudentManager manager = new StudentManager(
            new AccountAccessManager());

    @FXML private Button btnStudents;
    @FXML private Button btnTutors;
    @FXML private Button btnAreas;
    @FXML private Button btnCourses;
    @FXML private StackPane contentHost;
    @FXML private VBox listView;
    @FXML private Label lblStaffMember;
    @FXML private Label lblCount;
    @FXML private Button btnManageCourses;
    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cmbStatus;
    @FXML private TableView<Student> tblStudents;
    @FXML private TableColumn<Student, String> colEnrollment;
    @FXML private TableColumn<Student, String> colName;
    @FXML private TableColumn<Student, String> colEmail;
    @FXML private TableColumn<Student, String> colStatus;
    @FXML private TableColumn<Student, String> colInstitution;
    @FXML private TableColumn<Student, Student> colActions;

    private FilteredList<Student> filteredStudents;
    private boolean authorized;

    @FXML
    private void initialize() {
        User session = UserSessionManager.getCurrentUser();
        if (session == null || session.getRole() != UserRole.PERSONAL_ADMINISTRATIVO
                || session.getStatus() != UserStatus.ACTIVO) {
            listView.setDisable(true);
            return;
        }
        authorized = true;
        lblStaffMember.setText(fullName(session));
        configureTable();
        cmbStatus.setItems(FXCollections.observableArrayList(ALL_STATES,
                "Activo", "Inactivo", "Pendiente", "Bloqueado"));
        cmbStatus.setValue(ALL_STATES);
        cmbStatus.valueProperty().addListener((observable, previous, current) -> applyFilter());
        loadStudents();
    }

    @FXML
    private void handleSearch() {
        if (!authorized) {
            return;
        }
        String criterion = TextNormalizer.normalize(txtSearch.getText());
        AuthenticationTask.run(listView, () -> manager.search(criterion), students -> {
            showStudents(students);
            if (!criterion.isEmpty() && students.isEmpty()) {
                AuthenticationAlerts.showInformation("No se encontraron resultados");
            }
        });
    }

    @FXML
    private void handleRegister() {
        if (!authorized) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "GUIRegisterStudent.fxml"));
            Parent view = loader.load();
            RegisterStudentController controller = loader.getController();
            controller.configure(manager, this::showList);
            contentHost.getChildren().setAll(view);
        } catch (IOException exception) {
            showViewError(exception);
        }
    }

    @FXML
    private void handleShowList() {
        if (!isBusy()) {
            showList();
        }
    }

    @FXML
    private void handleShowTutors() {
        if (!authorized || isBusy()) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "TutorDashboard.fxml"));
            Parent view = loader.load();
            contentHost.getChildren().setAll(view);
            setNavigation(btnTutors);
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo abrir el módulo de tutores.", exception);
            AuthenticationAlerts.showError("No se pudo abrir el módulo de tutores.");
        }
    }

    @FXML
    private void handleShowAreas() {
        if (!authorized || isBusy()) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "AreaDashboard.fxml"));
            Parent view = loader.load();
            contentHost.getChildren().setAll(view);
            setNavigation(btnAreas);
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo abrir el módulo de áreas.", exception);
            AuthenticationAlerts.showError("No se pudo abrir el módulo de áreas.");
        }
    }

    @FXML
    private void handleShowCourses() {
        if (!authorized || isBusy()) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "CourseDashboard.fxml"));
            Parent view = loader.load();
            contentHost.getChildren().setAll(view);
            setNavigation(btnCourses);
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo abrir el módulo de cursos.", exception);
            AuthenticationAlerts.showError("No se pudo abrir el módulo de cursos.");
        }
    }

    @FXML
    private void handleShowManageCourses() {
        if (!authorized || isBusy()) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "ManageCourseDashboard.fxml"));
            Parent view = loader.load();
            contentHost.getChildren().setAll(view);
            setNavigation(btnManageCourses);
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo abrir la gestión de cursos.", exception);
            AuthenticationAlerts.showError("No se pudo abrir la gestión de cursos.");
        }
    }

    @FXML
    private void handleLogout() {
        if (!isBusy()) {
            AuthenticationNavigation.showLogin();
        }
    }

    private boolean isBusy() {
        return !contentHost.getChildren().isEmpty()
                && contentHost.getChildren().get(0).isDisabled();
    }

    private void loadStudents() {
        AuthenticationTask.run(listView, manager::findAll, this::showStudents);
    }

    private void showList() {
        setNavigation(btnStudents);
        contentHost.getChildren().setAll(listView);
        handleSearch();
    }

    private void setNavigation(Button selected) {
        setNavigationStyle(btnStudents, selected);
        setNavigationStyle(btnTutors, selected);
        setNavigationStyle(btnAreas, selected);
        setNavigationStyle(btnCourses, selected);
        setNavigationStyle(btnManageCourses, selected);
    }

    private void setNavigationStyle(Button button, Button selected) {
        button.getStyleClass().removeAll("nav-active", "nav-button");
        if (button == selected) {
            button.getStyleClass().add("nav-active");
        } else {
            button.getStyleClass().add("nav-button");
        }
    }

    private void configureTable() {
        colEnrollment.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getEnrollmentNumber()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(
                fullName(cell.getValue().getUser())));
        colEmail.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getUser().getInstitutionalEmail()));
        colInstitution.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getEducationalInstitution()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                statusText(cell.getValue().getUser().getStatus())));
        colActions.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        colActions.setCellFactory(column -> new TableCell<Student, Student>() {
            private final Button edit = new Button("Modificar");
            private final Button change = new Button("Cambiar estado");
            private final Button retry = new Button("Reenviar");
            private final HBox actions = new HBox(6, edit, change, retry);
            {
                edit.getStyleClass().add("outline-button");
                change.getStyleClass().add("status-button");
                retry.getStyleClass().add("outline-button");
                edit.setOnAction(event -> openEdit(getItem()));
                change.setOnAction(event -> confirmStatus(getItem()));
                retry.setOnAction(event -> retryEmail(getItem()));
            }
            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);
                if (empty || student == null) {
                    setGraphic(null);
                    return;
                }
                UserStatus status = student.getUser().getStatus();
                change.setDisable(status == UserStatus.BLOQUEADO);
                retry.setVisible(status == UserStatus.PENDIENTE);
                retry.setManaged(retry.isVisible());
                setGraphic(actions);
            }
        });
    }

    private void showStudents(List<Student> student) {
        filteredStudents = new FilteredList<>(FXCollections.observableArrayList(student));
        SortedList<Student> sorted = new SortedList<>(filteredStudents);
        sorted.comparatorProperty().bind(tblStudents.comparatorProperty());
        tblStudents.setItems(sorted);
        applyFilter();
    }

    private void applyFilter() {
        if (filteredStudents == null) {
            return;
        }
        String status = cmbStatus.getValue();
        filteredStudents.setPredicate(student -> status == null || ALL_STATES.equals(status)
                || status.equals(statusText(student.getUser().getStatus())));
        lblCount.setText(filteredStudents.size() + " registros");
    }

    private void openEdit(Student student) {
        if (student != null) {
            AuthenticationTask.run(listView, () -> manager.findById(student.getUserId()),
                    this::showEdit);
        }
    }

    private void showEdit(Student student) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "GUIUpdateStudent.fxml"));
            Parent view = loader.load();
            UpdateStudentController controller = loader.getController();
            controller.configure(manager, student, this::showList);
            contentHost.getChildren().setAll(view);
        } catch (IOException exception) {
            showViewError(exception);
        }
    }

    private void confirmStatus(Student student) {
        if (student == null || student.getUser().getStatus() == UserStatus.BLOQUEADO) {
            return;
        }
        UserStatus target = UserStatus.INACTIVO;
        if (student.getUser().getStatus() == UserStatus.INACTIVO) {
            target = UserStatus.ACTIVO;
        }
        ButtonType confirm = new ButtonType("Confirmar");
        ButtonType cancel = new ButtonType("Cancelar", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Está seguro de que desea cambiar el estado del estudiante "
                + fullName(student.getUser()) + " a " + statusText(target) + "?", confirm, cancel);
        alert.setTitle("SGPS");
        alert.setHeaderText("Cambiar estado");
        Optional<ButtonType> answer = alert.showAndWait();
        if (answer.isPresent() && answer.get() == confirm) {
            changeStatus(student.getUserId(), target);
        }
    }

    private void changeStatus(int userId, UserStatus target) {
        AuthenticationTask.run(listView, () -> manager.changeStatus(userId, target), status -> {
            AuthenticationAlerts.showInformation("Estado actualizado correctamente: " + statusText(status));
            handleSearch();
        });
    }

    private void retryEmail(Student student) {
        if (student != null) {
            AuthenticationTask.run(listView, () -> manager.retryActivationEmail(student.getUserId()),
                    result -> AuthenticationAlerts.showInformation("Correo de activación enviado."));
        }
    }

    private String fullName(User user) {
        return TextNormalizer.normalize(user.getFirstName() + " "
                + user.getPaternalSurname() + " "
                + TextNormalizer.normalize(user.getMaternalSurname()));
    }

    private String statusText(UserStatus status) {
        switch (status) {
            case ACTIVO: return "Activo";
            case INACTIVO: return "Inactivo";
            case PENDIENTE: return "Pendiente";
            case BLOQUEADO: return "Bloqueado";
            default: return status.name();
        }
    }

    private void showViewError(IOException exception) {
        LOGGER.log(Level.SEVERE, "No se pudo cargar el formulario de estudiante.", exception);
        AuthenticationAlerts.showError("No se pudo abrir el formulario.");
    }
}