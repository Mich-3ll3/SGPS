package mx.uv.sgps.model.pojo;

public class LoginCredentials {
    private final User user;
    private final String passwordHash;

    public LoginCredentials(User user, String passwordHash) {
        this.user = user;
        this.passwordHash = passwordHash;
    }

    public User getUser() {
        return user;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
