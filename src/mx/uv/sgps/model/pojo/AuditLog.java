package mx.uv.sgps.model.pojo;

import java.time.LocalDateTime;

/**
 *
 * @author m1ch3
 */

public class AuditLog {
    
    private int id;
    private int userId;
    private String actorName;
    private UserRole actorRole;
    private String action;
    private String entity;
    private Integer recordId;
    private String detail;
    private LocalDateTime date;

    public AuditLog() {
    }

    public AuditLog(int userId, String actorName, UserRole actorRole) {
        this.userId = userId;
        this.actorName = actorName;
        this.actorRole = actorRole;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getActorName() {
        return actorName;
    }

    public void setActorName(String actorName) {
        this.actorName = actorName;
    }

    public UserRole getActorRole() {
        return actorRole;
    }

    public void setActorRole(UserRole actorRole) {
        this.actorRole = actorRole;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getEntity() {
        return entity;
    }

    public void setEntity(String entity) {
        this.entity = entity;
    }

    public Integer getRecordId() {
        return recordId;
    }

    public void setRecordId(Integer recordId) {
        this.recordId = recordId;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }
    
}
