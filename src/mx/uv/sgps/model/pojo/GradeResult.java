package mx.uv.sgps.model.pojo;

/**
 *
 * @author brian
 */
public class GradeResult {

    private EnrollmentStatus status;
    private int attendancePercentage;
    private boolean definitive;

    public GradeResult() {
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public int getAttendancePercentage() {
        return attendancePercentage;
    }

    public void setAttendancePercentage(int attendancePercentage) {
        this.attendancePercentage = attendancePercentage;
    }

    public boolean isDefinitive() {
        return definitive;
    }

    public void setDefinitive(boolean definitive) {
        this.definitive = definitive;
    }
}
