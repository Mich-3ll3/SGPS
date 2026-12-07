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

import mx.uv.sgps.model.dao.AdministrativeStaffDAO;
import mx.uv.sgps.model.pojo.AdministrativeStaff;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.service.manager.AccountAccessManager;
import mx.uv.sgps.service.manager.AdministrativeStaffManager;
import mx.uv.sgps.service.manager.UserSessionManager;
import mx.uv.sgps.utils.TextNormalizer;

public class AdministratorDashboardController {
    private static final Logger LOGGER =
            Logger.getLogger(AdministratorDashboardController.class.getName());
    private static final String VIEW_PATH = "/mx/uv/sgps/view/fxml/";
    private static final String ALL_STATES = "Todos los estados";

    private final AdministrativeStaffManager manager = new AdministrativeStaffManager(
            new AdministrativeStaffDAO(), new AccountAccessManager());

    @FXML private StackPane contentHost;
    @FXML private VBox listView;
    @FXML private Label lblAdministrator;
    @FXML private Label lblCount;
    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cmbStatus;
    @FXML private TableView<AdministrativeStaff> tblStaff;
    @FXML private TableColumn<AdministrativeStaff, String> colPersonnel;
    @FXML private TableColumn<AdministrativeStaff, String> colName;
    @FXML private TableColumn<AdministrativeStaff, String> colEmail;
    @FXML private TableColumn<AdministrativeStaff, String> colStatus;
    @FXML private TableColumn<AdministrativeStaff, AdministrativeStaff> colActions;

    private FilteredList<AdministrativeStaff> filteredStaff;

    @FXML
    private void initialize() {
        User session = UserSessionManager.getCurrentUser();
        if (session == null || session.getRole() != UserRole.ADMINISTRADOR
                || session.getStatus() != UserStatus.ACTIVO) {
            listView.setDisable(true);
            return;
        }
        lblAdministrator.setText(fullName(session));
        configureTable();
        cmbStatus.setItems(FXCollections.observableArrayList(ALL_STATES,
                "Activo", "Inactivo", "Pendiente", "Bloqueado"));
        cmbStatus.setValue(ALL_STATES);
        cmbStatus.valueProperty().addListener((observable, previous, current) -> applyFilter());
        loadStaff();
    }

    @FXML
    private void handleSearch() {
        String criterion = TextNormalizer.normalize(txtSearch.getText());
        AuthenticationTask.run(listView, () -> manager.search(criterion), this::showStaff);
    }

    @FXML
    private void handleRegister() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "GUIRegisterAdministrativeStaff.fxml"));
            Parent view = loader.load();
            RegisterAdministrativeStaffController controller = loader.getController();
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
    private void handleLogout() {
        if (!isBusy()) {
            AuthenticationNavigation.showLogin();
        }
    }

    private boolean isBusy() {
        return !contentHost.getChildren().isEmpty()
                && contentHost.getChildren().get(0).isDisabled();
    }

    private void loadStaff() {
        AuthenticationTask.run(listView, manager::findAll, this::showStaff);
    }

    private void showList() {
        contentHost.getChildren().setAll(listView);
        handleSearch();
    }

    private void configureTable() {
        colPersonnel.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getPersonnelNumber()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(
                fullName(cell.getValue().getUser())));
        colEmail.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getUser().getInstitutionalEmail()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                statusText(cell.getValue().getUser().getStatus())));
        colActions.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        colActions.setCellFactory(column -> new TableCell<AdministrativeStaff, AdministrativeStaff>() {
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
            protected void updateItem(AdministrativeStaff staff, boolean empty) {
                super.updateItem(staff, empty);
                if (empty || staff == null) {
                    setGraphic(null);
                    return;
                }
                UserStatus status = staff.getUser().getStatus();
                change.setDisable(status == UserStatus.BLOQUEADO);
                retry.setVisible(status == UserStatus.PENDIENTE);
                retry.setManaged(retry.isVisible());
                setGraphic(actions);
            }
        });
    }

    private void showStaff(List<AdministrativeStaff> staff) {
        filteredStaff = new FilteredList<>(FXCollections.observableArrayList(staff));
        SortedList<AdministrativeStaff> sorted = new SortedList<>(filteredStaff);
        sorted.comparatorProperty().bind(tblStaff.comparatorProperty());
        tblStaff.setItems(sorted);
        applyFilter();
    }

    private void applyFilter() {
        if (filteredStaff == null) {
            return;
        }
        String status = cmbStatus.getValue();
        filteredStaff.setPredicate(staff -> status == null || ALL_STATES.equals(status)
                || status.equals(statusText(staff.getUser().getStatus())));
        lblCount.setText(filteredStaff.size() + " registros");
    }

    private void openEdit(AdministrativeStaff staff) {
        if (staff != null) {
            AuthenticationTask.run(listView, () -> manager.findById(staff.getUserId()),
                    this::showEdit);
        }
    }

    private void showEdit(AdministrativeStaff staff) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    VIEW_PATH + "GUIUpdateAdministrativeStaff.fxml"));
            Parent view = loader.load();
            UpdateAdministrativeStaffController controller = loader.getController();
            controller.configure(manager, staff, this::showList);
            contentHost.getChildren().setAll(view);
        } catch (IOException exception) {
            showViewError(exception);
        }
    }

    private void confirmStatus(AdministrativeStaff staff) {
        if (staff == null || staff.getUser().getStatus() == UserStatus.BLOQUEADO) {
            return;
        }
        UserStatus target = UserStatus.INACTIVO;
        if (staff.getUser().getStatus() == UserStatus.INACTIVO) {
            target = UserStatus.ACTIVO;
        }
        ButtonType confirm = new ButtonType("Confirmar");
        ButtonType cancel = new ButtonType("Cancelar", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Está seguro de que desea cambiar el estado del personal administrativo "
                + fullName(staff.getUser()) + " a " + statusText(target) + "?", confirm, cancel);
        alert.setTitle("SGPS");
        alert.setHeaderText("Cambiar estado");
        Optional<ButtonType> answer = alert.showAndWait();
        if (answer.isPresent() && answer.get() == confirm) {
            changeStatus(staff.getUserId(), target);
        }
    }

    private void changeStatus(int userId, UserStatus target) {
        AuthenticationTask.run(listView, () -> manager.changeStatus(userId, target), status -> {
            AuthenticationAlerts.showInformation("Estado actualizado correctamente: " + statusText(status));
            handleSearch();
        });
    }

    private void retryEmail(AdministrativeStaff staff) {
        if (staff != null) {
            AuthenticationTask.run(listView, () -> manager.retryActivationEmail(staff.getUserId()),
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
        LOGGER.log(Level.SEVERE, "No se pudo cargar el formulario de personal.", exception);
        AuthenticationAlerts.showError("No se pudo abrir el formulario.");
    }
}
