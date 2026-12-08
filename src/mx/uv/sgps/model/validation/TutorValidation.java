package mx.uv.sgps.model.validation;

public final class TutorValidation {

    private static final int MAX_PERSONNEL_LENGTH = 6;
    private static final String PERSONNEL_PATTERN = "^[0-9]+$";

    private TutorValidation() {
    }

    public static boolean isValidPersonnelNumber(String personnelNumber) {
        return InputValidation.isNotEmpty(personnelNumber)
                && InputValidation.isWithinMaxLength(personnelNumber, MAX_PERSONNEL_LENGTH)
                && InputValidation.matchesPattern(personnelNumber, PERSONNEL_PATTERN);
    }
}
