package mx.uv.sgps.model.validation;

/**
 *
 * @author m1ch3
 */

public class InputValidation {
    
     private InputValidation() {
    }

    public static boolean isNotNull(Object object) {
        return object != null;
    }

    public static boolean isNotEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isPositive(int number) {
        return number > 0;
    }

    public static boolean isWithinMaxLength(String value, int maxLength) {
        return value == null || value.length() <= maxLength;
    }

    public static boolean matchesPattern(String value, String pattern) {
        return value != null && value.matches(pattern);
    }
}
