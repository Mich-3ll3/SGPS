package mx.uv.sgps.model.validation;

/**
 *
 * @author m1ch3
 */

public class UserValidation {
    private static final int MAX_NAME_LENGTH = 60;
    private static final int MAX_SURNAME_LENGTH = 60;
    private static final int MAX_EMAIL_LENGTH = 255;

    private static final String NAME_PATTERN =
            "^[\\p{L}]+(?: [\\p{L}]+)*$";

    private static final String EMAIL_PATTERN =
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    private UserValidation() {
    }

    public static boolean isValidFirstName(String firstName) {
        return InputValidation.isNotEmpty(firstName)
                && InputValidation.isWithinMaxLength(firstName, MAX_NAME_LENGTH)
                && InputValidation.matchesPattern(firstName, NAME_PATTERN);
    }

    public static boolean isValidPaternalSurname(String paternalSurname) {
        return InputValidation.isNotEmpty(paternalSurname)
                && InputValidation.isWithinMaxLength(paternalSurname, MAX_SURNAME_LENGTH)
                && InputValidation.matchesPattern(paternalSurname, NAME_PATTERN);
    }

    public static boolean isValidMaternalSurname(String maternalSurname) {
        return !InputValidation.isNotEmpty(maternalSurname)
                || (InputValidation.isWithinMaxLength(maternalSurname, MAX_SURNAME_LENGTH)
                && InputValidation.matchesPattern(maternalSurname, NAME_PATTERN));
    }

    public static boolean isValidInstitutionalEmail(String email) {
        return InputValidation.isNotEmpty(email)
                && InputValidation.isWithinMaxLength(email, MAX_EMAIL_LENGTH)
                && InputValidation.matchesPattern(email, EMAIL_PATTERN);
    }
}
