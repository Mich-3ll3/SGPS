package mx.uv.sgps.model.validation;

public final class StudentValidation {
    private static final int MAX_ENROLLMENT_LENGTH = 10;
    private static final int MAX_INSTITUTION_LENGTH = 255;
    private static final String ENROLLMENT_PATTERN = "^[A-Za-z0-9]+$";

    private StudentValidation() {
    }

    public static boolean isValidEnrollmentNumber(String enrollmentNumber) {
        return InputValidation.isNotEmpty(enrollmentNumber)
                && InputValidation.isWithinMaxLength(enrollmentNumber, MAX_ENROLLMENT_LENGTH)
                && InputValidation.matchesPattern(enrollmentNumber, ENROLLMENT_PATTERN);
    }

    public static boolean isValidEducationalInstitution(String institution) {
        return InputValidation.isNotEmpty(institution)
                && InputValidation.isWithinMaxLength(institution, MAX_INSTITUTION_LENGTH);
    }
}
