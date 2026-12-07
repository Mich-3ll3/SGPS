package mx.uv.sgps.model.validation;

public class AuthenticationValidation {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 64;

    private static final String UPPERCASE_PATTERN = ".*[A-Z].*";
    private static final String NUMBER_PATTERN = ".*[0-9].*";
    private static final String SPECIAL_CHARACTER_PATTERN = ".*[@#$%^&+=!].*";
    private static final String TOKEN_PATTERN = "^[A-Za-z0-9_-]{43}$";

    private AuthenticationValidation() {
    }

    public static boolean isValidLoginPassword(String password) {
        return InputValidation.isNotNull(password)
                && !password.isEmpty()
                && InputValidation.isWithinMaxLength(password, MAX_PASSWORD_LENGTH);
    }

    public static boolean isValidNewPassword(String password) {
        return isValidLoginPassword(password)
                && password.length() >= MIN_PASSWORD_LENGTH
                && InputValidation.matchesPattern(password, UPPERCASE_PATTERN)
                && InputValidation.matchesPattern(password, NUMBER_PATTERN)
                && InputValidation.matchesPattern(password, SPECIAL_CHARACTER_PATTERN);
    }

    public static boolean passwordsMatch(String password, String confirmation) {
        return InputValidation.isNotNull(password)
                && password.equals(confirmation);
    }

    public static boolean isValidToken(String token) {
        return InputValidation.matchesPattern(token, TOKEN_PATTERN);
    }
}