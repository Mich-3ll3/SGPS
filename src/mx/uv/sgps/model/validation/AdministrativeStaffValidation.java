package mx.uv.sgps.model.validation;

/**
 *
 * @author m1ch3
 */

public class AdministrativeStaffValidation {
    
    private static final int MAX_PERSONNEL_NUMBER_LENGTH = 6;
    private static final String PERSONNEL_NUMBER_PATTERN = "^[0-9]+$";

    private AdministrativeStaffValidation() {
        
    }

    public static boolean isValidPersonnelNumber(String personnelNumber) {
        return InputValidation.isNotEmpty(personnelNumber)
                && InputValidation.isWithinMaxLength(
                        personnelNumber, MAX_PERSONNEL_NUMBER_LENGTH)
                && InputValidation.matchesPattern(
                        personnelNumber, PERSONNEL_NUMBER_PATTERN);
    }
}
