package mx.uv.sgps.model.pojo;

import java.time.LocalDateTime;

/**
 *
 * @author brian
 */
public class Attendance {

    private int guardId;
    private AttendanceStatus status;
    private int registeredBy;
    private LocalDateTime registrationDate;

    public Attendance() {
    }

    public Attendance(int guardId, AttendanceStatus status, int registeredBy) {
        this.guardId = guardId;
        this.status = status;
        this.registeredBy = registeredBy;
    }

    public int getGuardId() {
        return guardId;
    }

    public void setGuardId(int guardId) {
        this.guardId = guardId;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public int getRegisteredBy() {
        return registeredBy;
    }

    public void setRegisteredBy(int registeredBy) {
        this.registeredBy = registeredBy;
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

}