package mx.uv.sgps.controller;

import java.util.Objects;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.manager.StudentManager;

public class UpdateStudentController {
    @FXML private VBox form;
    @FXML private TextField txtEmail;
    @FXML private TextField txtFirstName;
    @FXML private TextField txtPaternalSurname;
    @FXML private TextField txtMaternalSurname;
    @FXML private TextField txtEnrollmentNumber;
    @FXML private TextField txtInstitution;

    private StudentManager manager;
    private Student selected;
    private Runnable onBack;

    void configure(StudentManager manager, Student student,
            Runnable onBack) {
        this.manager = manager;
        this.selected = student;
        this.onBack = onBack;
        User user = student.getUser();
        txtEmail.setText(user.getInstitutionalEmail());
        txtEnrollmentNumber.setText(student.getEnrollmentNumber());
        txtInstitution.setText(student.getEducationalInstitution());
        txtFirstName.setText(user.getFirstName());
        txtPaternalSurname.setText(user.getPaternalSurname());
        txtMaternalSurname.setText(user.getMaternalSurname());
    }

    @FXML
    private void handleSave() {
        if (restoreIdentifiers()) {
            return;
        }
        Student edited = readChanges();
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

    private boolean restoreIdentifiers() {
        String email = selected.getUser().getInstitutionalEmail();
        String enrollmentNumber = selected.getEnrollmentNumber();
        if (!Objects.equals(email, txtEmail.getText())
                || !Objects.equals(enrollmentNumber, txtEnrollmentNumber.getText())) {
            txtEmail.setText(email);
            txtEnrollmentNumber.setText(enrollmentNumber);
            AuthenticationAlerts.showWarning(
                    "Los identificadores institucionales no se pueden modificar");
            return true;
        }
        return false;
    }

    private Student readChanges() {
        User user = new User();
        user.setId(selected.getUserId());
        user.setInstitutionalEmail(txtEmail.getText());
        user.setFirstName(txtFirstName.getText());
        user.setPaternalSurname(txtPaternalSurname.getText());
        user.setMaternalSurname(txtMaternalSurname.getText());
        Student student = new Student(selected.getUserId(),
                txtEnrollmentNumber.getText(), txtInstitution.getText());
        student.setUser(user);
        return student;
    }
}
