package mx.uv.sgps.model.validation;

import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.Guard;
import mx.uv.sgps.model.pojo.WeekDay;

/**
 *
 * @author brian
 */
public class GuardValidationTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Test
    public void testIsValidTimeRangeWithIncreasingTimesReturnsTrue() {
        boolean result = GuardValidation.isValidTimeRange(LocalTime.of(8, 0),
                LocalTime.of(10, 0));

        assertTrue(result);
    }

    @Test
    public void testIsValidTimeRangeWithEqualTimesReturnsFalse() {
        boolean result = GuardValidation.isValidTimeRange(LocalTime.of(8, 0),
                LocalTime.of(8, 0));

        assertFalse(result);
    }

    @Test
    public void testIsValidTimeRangeWithNullReturnsFalse() {
        boolean result = GuardValidation.isValidTimeRange(null, LocalTime.of(8, 0));

        assertFalse(result);
    }

    @Test
    public void testGetWeekDayReturnsMonday() {
        WeekDay result = GuardValidation.getWeekDay(MONDAY);

        assertEquals(WeekDay.LUNES, result);
    }

    @Test
    public void testIsWithinCourseDatesInsideRangeReturnsTrue() {
        boolean result = GuardValidation.isWithinCourseDates(MONDAY, buildCourse());

        assertTrue(result);
    }

    @Test
    public void testIsWithinCourseDatesAfterEndReturnsFalse() {
        boolean result = GuardValidation.isWithinCourseDates(LocalDate.of(2027, 2, 1),
                buildCourse());

        assertFalse(result);
    }

    @Test
    public void testFitsInScheduleInsideBlockReturnsTrue() {
        boolean result = GuardValidation.fitsInSchedule(buildGuard(9, 11), buildBlock());

        assertTrue(result);
    }

    @Test
    public void testFitsInScheduleOutsideBlockReturnsFalse() {
        boolean result = GuardValidation.fitsInSchedule(buildGuard(11, 13), buildBlock());

        assertFalse(result);
    }

    private Course buildCourse() {
        Course course = new Course();

        course.setStartDate(LocalDate.of(2026, 8, 1));
        course.setEndDate(LocalDate.of(2027, 1, 31));

        return course;
    }

    private CourseSchedule buildBlock() {
        CourseSchedule block = new CourseSchedule(1, LocalTime.of(8, 0), LocalTime.of(12, 0));

        block.setDayOfWeek(WeekDay.LUNES);

        return block;
    }

    private Guard buildGuard(int startHour, int endHour) {
        Guard guard = new Guard(1, MONDAY, LocalTime.of(startHour, 0));

        guard.setEndTime(LocalTime.of(endHour, 0));

        return guard;
    }
}
