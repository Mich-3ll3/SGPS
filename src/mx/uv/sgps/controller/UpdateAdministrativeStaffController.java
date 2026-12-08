package mx.uv.sgps.controller;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.AdministrativeStaff;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.manager.AdministrativeStaffManager;

public class UpdateAdministrativeStaffController {
    @FXML private VBox form;
    @FXML private TextField txtEmail;
    @FXML private TextField txtFirstName;
    @FXML private TextField txtPaternalSurname;
    @FXML private TextField txtMaternalSurname;
    @FXML private TextField txtPersonnelNumber;

    private AdministrativeStaffManager manager;
    private AdministrativeStaff selected;
    private Runnable onBack;

    void configure(AdministrativeStaffManager manager, AdministrativeStaff staff,
            Runnable onBack) {
        this.manager = manager;
        this.selected = staff;
        this.onBack = onBack;
        User user = staff.getUser();
        txtEmail.setText(user.getInstitutionalEmail());
        txtPersonnelNumber.setText(staff.getPersonnelNumber());
        txtFirstName.setText(user.getFirstName());
        txtPaternalSurname.setText(user.getPaternalSurname());
        txtMaternalSurname.setText(user.getMaternalSurname());
    }

    @FXML
    private void handleSave() {
        AdministrativeStaff edited = readChanges();
        AuthenticationTask.run(form, () -> {
            manager.update(edited);
            return null;
        }, result -> {
            AuthenticationAlerts.showInformation("Cambios guardados correctamente");
            onBack.run();
        });
    }

    @FXML
    private void handleCancel() {
        AuthenticationAlerts.showInformation("Modificación cancelada.");
        onBack.run();
    }

    private AdministrativeStaff readChanges() {
        User user = new User();
        user.setId(selected.getUserId());
        user.setInstitutionalEmail(txtEmail.getText());
        user.setFirstName(txtFirstName.getText());
        user.setPaternalSurname(txtPaternalSurname.getText());
        user.setMaternalSurname(txtMaternalSurname.getText());
        AdministrativeStaff staff = new AdministrativeStaff(selected.getUserId(),
                txtPersonnelNumber.getText());
        staff.setUser(user);
        return staff;
    }
}
