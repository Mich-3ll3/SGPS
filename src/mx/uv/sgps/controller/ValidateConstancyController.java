package mx.uv.sgps.controller;

import java.awt.Desktop;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.CertificateReviewDetails;
import mx.uv.sgps.model.pojo.CertificateStatus;
import mx.uv.sgps.service.manager.CertificateManager;

public class ValidateConstancyController {

    private static final Logger LOGGER =
            Logger.getLogger(ValidateConstancyController.class.getName());

    private final CertificateManager manager =
            new CertificateManager();

    private CertificateReviewDetails selectedDetails;

    @FXML private VBox module;
    @FXML private VBox listPanel;
    @FXML private VBox reviewPanel;

    @FXML private TextField txtSearch;
    @FXML private TextArea txtComment;

    @FXML private Label lblEmpty;
    @FXML private Label lblSearchResult;
    @FXML private Label lblStudent;
    @FXML private Label lblCourse;
    @FXML private Label lblArea;
    @FXML private Label lblGrade;
    @FXML private Label lblAttendance;
    @FXML private Label lblHours;
    @FXML private Label lblFile;
    @FXML private Label lblStudentComment;

    @FXML private Button btnView;

    @FXML
    private ComboBox<CertificateStatus> cmbDecision;

    @FXML
    private TableView<CertificateReviewDetails> tblCertificates;

    @FXML
    private TableColumn<CertificateReviewDetails, String> colEnrollment;

    @FXML
    private TableColumn<CertificateReviewDetails, String> colStudent;

    @FXML
    private TableColumn<CertificateReviewDetails, String> colCourse;

    @FXML
    private TableColumn<CertificateReviewDetails, String> colArea;

    @FXML
    private TableColumn<CertificateReviewDetails, String> colStatus;

    @FXML
    private void initialize() {

        configureTable();

        cmbDecision.setItems(FXCollections.observableArrayList(
                CertificateStatus.APROBADA,
                CertificateStatus.RECHAZADA));

        btnView.disableProperty().bind(
                tblCertificates.getSelectionModel()
                        .selectedItemProperty().isNull());

        tblCertificates.getSelectionModel()
                .selectedItemProperty().addListener(
                        (observable, oldValue, newValue) -> clearReview());

        loadPending("");
    }

    private void configureTable() {

        colEnrollment.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getEnrollmentNumber()));

        colStudent.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getStudentName()));

        colCourse.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getCourseName()));

        colArea.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getAreaName()));

        colStatus.setCellValueFactory(data ->
                new ReadOnlyStringWrapper("En revisión"));
    }

    private void loadPending(String criterion) {

        clearReview();

        AuthenticationTask.run(
                module,
                () -> manager.searchPending(criterion),
                certificates -> showPending(certificates, criterion));
    }

    private void showPending(
            List<CertificateReviewDetails> certificates,
            String criterion) {

        tblCertificates.getSelectionModel().clearSelection();

        tblCertificates.setItems(
                FXCollections.observableArrayList(certificates));

        boolean empty = certificates.isEmpty();
        boolean noPending = empty && criterion.trim().isEmpty();

        setVisible(lblEmpty, noPending);
        setVisible(listPanel, !noPending);

        if (empty) {
            lblSearchResult.setText("No se encontraron resultados");
        } else {
            lblSearchResult.setText(
                    certificates.size() + " constancias por revisar");
        }
    }

    @FXML
    private void handleSearch() {
        loadPending(txtSearch.getText().trim());
    }

    @FXML
    private void handleClearSearch() {
        txtSearch.clear();
        loadPending("");
    }

    @FXML
    private void handleView() {

        CertificateReviewDetails selected =
                tblCertificates.getSelectionModel().getSelectedItem();

        if (selected == null) {
            AuthenticationAlerts.showWarning(
                    "Selecciona una constancia.");
            return;
        }

        int certificateId = selected.getCertificate().getId();

        AuthenticationTask.run(
                module,
                () -> {
                    try {
                        return manager.findReviewDetails(certificateId);
                    } catch (CertificateManager.AlreadyReviewedException exception) {
                        return null;
                    }
                },
                this::showReview);
    }

    private void showReview(CertificateReviewDetails details) {

        if (details == null) {
            handleAlreadyReviewed();
            return;
        }

        if (!openPdf(details.getCertificate().getFilePath())) {
            clearReview();
            return;
        }

        selectedDetails = details;

        lblStudent.setText(details.getStudentName());
        lblCourse.setText(details.getCourseName());
        lblArea.setText(details.getAreaName());

        lblGrade.setText(
                formatNumber(details.getGrade(), ""));

        lblAttendance.setText(
                formatNumber(details.getAttendancePercentage(), " %"));

        lblHours.setText(
                formatNumber(details.getFulfilledHours(), " h"));

        lblFile.setText(details.getCertificate().getFilePath());

        lblStudentComment.setText(
                details.getCertificate().getStudentComment());

        setVisible(reviewPanel, true);
    }

    private String formatNumber(BigDecimal value, String suffix) {

        if (value == null) {
            return "Pendiente";
        }

        return value.toPlainString() + suffix;
    }

    @FXML
    private void handleReopenPdf() {

        if (selectedDetails != null) {
            if (!openPdf(selectedDetails.getCertificate().getFilePath())) {
                clearReview();
            }
        }
    }

    private boolean openPdf(String filePath) {

        try {
            Path path = resolveFilePath(filePath);

            if (!Files.isRegularFile(path)
                    || !Files.isReadable(path)
                    || !Desktop.isDesktopSupported()
                    || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {

                throw new IOException("PDF no disponible.");
            }

            Desktop.getDesktop().open(path.toFile());

            return true;

        } catch (IOException | RuntimeException exception) {

            LOGGER.log(Level.WARNING,
                    "No fue posible abrir la constancia.", exception);

            AuthenticationAlerts.showError(
                    "No fue posible visualizar la constancia");

            return false;
        }
    }

    private Path resolveFilePath(String filePath) {

        Path path = Paths.get(filePath);

        String directory =
                System.getenv("SGPS_CERTIFICATE_DIR");

        if (!path.isAbsolute()
                && directory != null
                && !directory.trim().isEmpty()) {

            path = Paths.get(directory).resolve(path);
        }

        return path.normalize();
    }

    @FXML
    private void handleSave() {

        if (selectedDetails == null) {
            return;
        }

        CertificateStatus decision = cmbDecision.getValue();
        String comment = txtComment.getText();

        int certificateId =
                selectedDetails.getCertificate().getId();

        AuthenticationTask.run(
                module,
                () -> {
                    try {
                        manager.validate(
                                certificateId, decision, comment);

                        return true;

                    } catch (CertificateManager.AlreadyReviewedException exception) {
                        return false;
                    }
                },
                this::handleValidationResult);
    }

    private void handleValidationResult(boolean success) {

        if (!success) {
            handleAlreadyReviewed();
            return;
        }

        AuthenticationAlerts.showInformation(
                "Dictamen de constancia guardado correctamente");

        clearReview();
        txtSearch.clear();
        loadPending("");
    }

    private void handleAlreadyReviewed() {

        AuthenticationAlerts.showWarning(
                "La constancia ya fue evaluada");

        txtSearch.clear();
        loadPending("");
    }

    @FXML
    private void handleCancel() {

        clearReview();
        tblCertificates.getSelectionModel().clearSelection();
    }

    private void clearReview() {

        selectedDetails = null;

        cmbDecision.getSelectionModel().clearSelection();
        txtComment.clear();

        setVisible(reviewPanel, false);
    }

    private void setVisible(javafx.scene.Node node, boolean visible) {

        node.setVisible(visible);
        node.setManaged(visible);
    }
}