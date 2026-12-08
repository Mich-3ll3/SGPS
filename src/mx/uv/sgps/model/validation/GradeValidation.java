package mx.uv.sgps.model.validation;

import java.math.BigDecimal;

/**
 *
 * @author brian
 */
public final class GradeValidation {

    private static final String GRADE_PATTERN = "\\d{1,2}(\\.\\d{1,2})?";
    private static final BigDecimal MINIMUM_GRADE = BigDecimal.ZERO;
    private static final BigDecimal MAXIMUM_GRADE = BigDecimal.TEN;
    private static final BigDecimal MINIMUM_PASSING_GRADE = new BigDecimal("6");
    private static final int MINIMUM_ATTENDANCE_PERCENTAGE = 70;
    private static final int PERCENTAGE_FACTOR = 100;

    private GradeValidation() {
    }

    public static boolean isValidGrade(String text) {
        if (text == null || !text.trim().matches(GRADE_PATTERN)) {
            return false;
        }

        BigDecimal grade = new BigDecimal(text.trim());

        return grade.compareTo(MINIMUM_GRADE) >= 0 && grade.compareTo(MAXIMUM_GRADE) <= 0;
    }

    public static BigDecimal parseGrade(String text) {
        return new BigDecimal(text.trim());
    }

    public static boolean isPassingGrade(BigDecimal grade) {
        return grade != null && grade.compareTo(MINIMUM_PASSING_GRADE) >= 0;
    }

    public static boolean hasSufficientAttendance(int attended, int required) {
        return required > 0
                && attended * PERCENTAGE_FACTOR >= MINIMUM_ATTENDANCE_PERCENTAGE * required;
    }

    public static int calculatePercentage(int attended, int required) {
        if (required <= 0) {
            return 0;
        }

        return Math.round((float) attended * PERCENTAGE_FACTOR / required);
    }
}
