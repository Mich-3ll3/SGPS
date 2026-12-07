package mx.uv.sgps.model.validation;

public final class AreaValidation {

    private static final int MAX_CODE_LENGTH = 10;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final String CODE_PATTERN = "^[A-Za-z0-9_-]+$";

    private AreaValidation() {
    }

    public static boolean isValidCode(String code) {
        return InputValidation.isNotEmpty(code)
                && InputValidation.isWithinMaxLength(code, MAX_CODE_LENGTH)
                && InputValidation.matchesPattern(code, CODE_PATTERN);
    }

    public static boolean isValidName(String name) {
        return InputValidation.isNotEmpty(name)
                && InputValidation.isWithinMaxLength(name, MAX_NAME_LENGTH);
    }

    public static boolean isValidDescription(String description) {
        return InputValidation.isNotEmpty(description)
                && InputValidation.isWithinMaxLength(description, MAX_DESCRIPTION_LENGTH);
    }
}
