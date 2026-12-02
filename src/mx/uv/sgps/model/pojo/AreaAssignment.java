package mx.uv.sgps.model.pojo;

import java.time.LocalDateTime;

/**
 *
 * @author brian
 */
public class AreaAssignment {

    private int id;
    private int studentId;
    private int areaId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private int assignedBy;
    private Integer closedBy;
    private String closureReason;
    private String comment;

    public AreaAssignment() {
    }

    public AreaAssignment(int studentId, int areaId, int assignedBy) {
        this.studentId = studentId;
        this.areaId = areaId;
        this.assignedBy = assignedBy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getAreaId() {
        return areaId;
    }

    public void setAreaId(int areaId) {
        this.areaId = areaId;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public int getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(int assignedBy) {
        this.assignedBy = assignedBy;
    }

    public Integer getClosedBy() {
        return closedBy;
    }

    public void setClosedBy(Integer closedBy) {
        this.closedBy = closedBy;
    }

    public String getClosureReason() {
        return closureReason;
    }

    public void setClosureReason(String closureReason) {
        this.closureReason = closureReason;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

}