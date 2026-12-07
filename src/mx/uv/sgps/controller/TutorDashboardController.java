package mx.uv.sgps.controller;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.service.manager.AccountAccessManager;
import mx.uv.sgps.service.manager.TutorManager;
import mx.uv.sgps.utils.TextNormalizer;

public class TutorDashboardController {

    private static final Logger LOGGER = Logger.getLogger(TutorDashboardController.class.getName());
    private static final String REGISTER_VIEW = "/mx/uv/sgps/view/fxml/GUIRegisterAdvisor.fxml";
    private final TutorManager manager = new TutorManager(new AccountAccessManager());

    @FXML private VBox tutorList;
    @FXML private TextField txtSearch;
    @FXML private Label lblCount;
    @FXML private TableView<Tutor> tblTutors;
    @FXML private TableColumn<Tutor, String> colPersonnel;
    @FXML private TableColumn<Tutor, String> colName;
    @FXML private TableColumn<Tutor, String> colEmail;
    @FXML private TableColumn<Tutor, String> colStatus;
    @FXML private TableColumn<Tutor, Tutor> colActions;

    @FXML
    private void initialize() {
        configureTable();
        AuthenticationTask.run(tutorList, manager::findAll, this::showTutors);
    }

    @FXML
    private void handleSearch() {
        String criterion = TextNormalizer.normalize(txtSearch.getText());
        AuthenticationTask.run(tutorList, () -> manager.search(criterion), tutors -> {
            showTutors(tutors);
            if (!criterion.isEmpty() && tutors.isEmpty()) {
                AuthenticationAlerts.showInformation("No se encontraron resultados");
            }
        });
    }

    @FXML
    private void handleRegister() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(REGISTER_VIEW));
            Parent view = loader.load();
            Stage dialog = new Stage();
            dialog.initOwner(tutorList.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("SGPS - Registrar tutor");
            ScrollPane scroll = new ScrollPane(view);
            scroll.setFitToWidth(true);
            scroll.setFitToHeight(true);
            dialog.setScene(new Scene(scroll, 820, 650));
            RegisterTutorController controller = loader.getController();
            controller.configure(manager, dialog::close);
            dialog.setOnCloseRequest(event -> {
                if (view.isDisabled()) {
                    event.consume();
                }
            });
            dialog.showAndWait();
            handleSearch();
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el formulario de tutor.", exception);
            AuthenticationAlerts.showError("No se pudo abrir el formulario.");
        }
    }

    private void configureTable() {
        colPersonnel.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getPersonnelNumber()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(fullName(cell.getValue().getUser())));
        colEmail.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getUser().getInstitutionalEmail()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                statusText(cell.getValue().getUser().getStatus())));
        colActions.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        colActions.setCellFactory(column -> new TableCell<Tutor, Tutor>() {
            private final Button retry = new Button("Reenviar activación");
            {
                retry.getStyleClass().add("outline-button");
                retry.setOnAction(event -> retryEmail(getItem()));
            }
            @Override
            protected void updateItem(Tutor tutor, boolean empty) {
                super.updateItem(tutor, empty);
                if (empty || tutor == null || tutor.getUser().getStatus() != UserStatus.PENDIENTE) {
                    setGraphic(null);
                } else {
                    setGraphic(retry);
                }
            }
        });
    }

    private void showTutors(List<Tutor> tutors) {
        tblTutors.setItems(FXCollections.observableArrayList(tutors));
        lblCount.setText(tutors.size() + " registros");
    }

    private void retryEmail(Tutor tutor) {
        if (tutor != null) {
            AuthenticationTask.run(tutorList, () -> manager.retryActivationEmail(tutor.getUserId()),
                    result -> AuthenticationAlerts.showInformation("Correo de activación enviado."));
        }
    }

    private String fullName(User user) {
        return TextNormalizer.normalize(user.getFirstName() + " " + user.getPaternalSurname()
                + " " + TextNormalizer.normalize(user.getMaternalSurname()));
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
}
