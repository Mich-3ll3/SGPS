package mx.uv.sgps.model.pojo;

public class AccountToken {
    private final int userId;
    private final String tokenHash;
    private final TokenPurpose purpose;

    public AccountToken(int userId, String tokenHash, TokenPurpose purpose) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.purpose = purpose;
    }

    public int getUserId() {
        return userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public TokenPurpose getPurpose() {
        return purpose;
    }
}
