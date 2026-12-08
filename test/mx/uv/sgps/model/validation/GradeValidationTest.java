package mx.uv.sgps.model.validation;

import java.math.BigDecimal;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 *
 * @author brian
 */
public class GradeValidationTest {

    @Test
    public void testIsValidGradeWithDecimalReturnsTrue() {
        boolean result = GradeValidation.isValidGrade("8.5");

        assertTrue(result);
    }

    @Test
    public void testIsValidGradeWithTenReturnsTrue() {
        boolean result = GradeValidation.isValidGrade("10");

        assertTrue(result);
    }

    @Test
    public void testIsValidGradeAboveTenReturnsFalse() {
        boolean result = GradeValidation.isValidGrade("10.5");

        assertFalse(result);
    }

    @Test
    public void testIsValidGradeWithLettersReturnsFalse() {
        boolean result = GradeValidation.isValidGrade("abc");

        assertFalse(result);
    }

    @Test
    public void testIsValidGradeWithNullReturnsFalse() {
        boolean result = GradeValidation.isValidGrade(null);

        assertFalse(result);
    }

    @Test
    public void testIsValidGradeWithThreeDecimalsReturnsFalse() {
        boolean result = GradeValidation.isValidGrade("7.555");

        assertFalse(result);
    }

    @Test
    public void testIsPassingGradeWithSixReturnsTrue() {
        boolean result = GradeValidation.isPassingGrade(new BigDecimal("6"));

        assertTrue(result);
    }

    @Test
    public void testIsPassingGradeBelowSixReturnsFalse() {
        boolean result = GradeValidation.isPassingGrade(new BigDecimal("5.99"));

        assertFalse(result);
    }

    @Test
    public void testHasSufficientAttendanceWithSeventyPercentReturnsTrue() {
        boolean result = GradeValidation.hasSufficientAttendance(7, 10);

        assertTrue(result);
    }

    @Test
    public void testHasSufficientAttendanceBelowSeventyPercentReturnsFalse() {
        boolean result = GradeValidation.hasSufficientAttendance(6, 10);

        assertFalse(result);
    }

    @Test
    public void testCalculatePercentageWithoutRequiredReturnsZero() {
        int result = GradeValidation.calculatePercentage(0, 0);

        assertEquals(0, result);
    }

    @Test
    public void testCalculatePercentageReturnsRoundedValue() {
        int result = GradeValidation.calculatePercentage(1, 2);

        assertEquals(50, result);
    }
}
