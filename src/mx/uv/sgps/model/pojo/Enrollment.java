package mx.uv.sgps.model.pojo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 *
 * @author brian
 */
public class Enrollment {

    private int id;
    private int areaAssignmentId;
    private int courseId;
    private int areaId;
    private LocalDateTime enrollmentDate;
    private EnrollmentStatus status;
    private EnrollmentType type = EnrollmentType.PRIMERA_VEZ;
    private BigDecimal grade;
    private String gradeComment;
    private Integer gradedBy;
    private LocalDateTime gradeDate;

    public Enrollment() {
    }

    public Enrollment(int areaAssignmentId, int courseId, int areaId) {
        this.areaAssignmentId = areaAssignmentId;
        this.courseId = courseId;
        this.areaId = areaId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAreaAssignmentId() {
        return areaAssignmentId;
    }

    public void setAreaAssignmentId(int areaAssignmentId) {
        this.areaAssignmentId = areaAssignmentId;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public int getAreaId() {
        return areaId;
    }

    public void setAreaId(int areaId) {
        this.areaId = areaId;
    }

    public LocalDateTime getEnrollmentDate() {
        return enrollmentDate;
    }

    public void setEnrollmentDate(LocalDateTime enrollmentDate) {
        this.enrollmentDate = enrollmentDate;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public BigDecimal getGrade() {
        return grade;
    }

    public void setGrade(BigDecimal grade) {
        this.grade = grade;
    }

    public String getGradeComment() {
        return gradeComment;
    }

    public void setGradeComment(String gradeComment) {
        this.gradeComment = gradeComment;
    }

    public Integer getGradedBy() {
        return gradedBy;
    }

    public void setGradedBy(Integer gradedBy) {
        this.gradedBy = gradedBy;
    }

    public LocalDateTime getGradeDate() {
        return gradeDate;
    }

    public void setGradeDate(LocalDateTime gradeDate) {
        this.gradeDate = gradeDate;
    }

    public EnrollmentType getType() {
        return type;
    }

    public void setType(EnrollmentType type) {
        this.type = type;
    }
}
