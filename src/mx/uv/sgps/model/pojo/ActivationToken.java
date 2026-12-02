package mx.uv.sgps.model.pojo;

import java.time.LocalDateTime;

/**
 *
 * @author m1ch3
 */
public class ActivationToken {
    
    private int id;
    private int userId;
    private String tokenHash;
    private LocalDateTime expirationDate;
    private boolean used;
    private LocalDateTime usageDate;
    private LocalDateTime creationDate;
    
    public ActivationToken() {
    }

    public ActivationToken(int userId, String tokenHash,
            LocalDateTime expirationDate) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.expirationDate = expirationDate;
        this.used = false;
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

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public LocalDateTime getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDateTime expirationDate) {
        this.expirationDate = expirationDate;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }

    public LocalDateTime getUsageDate() {
        return usageDate;
    }

    public void setUsageDate(LocalDateTime usageDate) {
        this.usageDate = usageDate;
    }

    public LocalDateTime getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDateTime creationDate) {
        this.creationDate = creationDate;
    }
    
    
}
