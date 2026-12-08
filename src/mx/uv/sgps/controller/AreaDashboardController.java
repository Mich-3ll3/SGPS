package mx.uv.sgps.controller;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.service.manager.AreaManager;
import mx.uv.sgps.utils.TextNormalizer;

public class AreaDashboardController {
    private static final Logger LOGGER = Logger.getLogger(AreaDashboardController.class.getName());
    private static final String REGISTER_VIEW = "/mx/uv/sgps/view/fxml/GUIRegisterArea.fxml";
    private final AreaManager manager = new AreaManager();

    @FXML private VBox areaList;
    @FXML private TextField txtSearch;
    @FXML private Label lblCount;
    @FXML private TableView<Area> tblAreas;
    @FXML private TableColumn<Area, String> colCode;
    @FXML private TableColumn<Area, String> colName;
    @FXML private TableColumn<Area, String> colDescription;
    @FXML private TableColumn<Area, String> colStatus;

    @FXML
    private void initialize() {
        colCode.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCode()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        colDescription.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDescription()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(statusText(cell.getValue().getStatus())));
        handleSearch();
    }

    @FXML
    private void handleSearch() {
        String criterion = TextNormalizer.normalize(txtSearch.getText());
        AuthenticationTask.run(areaList, () -> manager.search(criterion), areas -> {
            showAreas(areas);
            if (!criterion.isEmpty() && areas.isEmpty()) {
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
            dialog.initOwner(areaList.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("SGPS - Registrar área");
            dialog.setScene(new Scene(view, 740, 570));
            RegisterAreaController controller = loader.getController();
            controller.configure(manager);
            dialog.setOnCloseRequest(event -> {
                if (view.isDisabled()) {
                    event.consume();
                }
            });
            dialog.showAndWait();
            handleSearch();
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el formulario de área.", exception);
            AuthenticationAlerts.showError("No se pudo abrir el formulario.");
        }
    }

    private void showAreas(List<Area> areas) {
        tblAreas.setItems(FXCollections.observableArrayList(areas));
        lblCount.setText(areas.size() + " registros");
    }

    private String statusText(RecordStatus status) {
        if (status == RecordStatus.ACTIVO) {
            return "Activo";
        }
        return "Inactivo";
    }
}
