package mx.uv.sgps.model.validation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.ScheduledCourse;
import mx.uv.sgps.model.pojo.WeekDay;

/**
 *
 * @author brian
 */
public class ScheduleValidationTest {

    @Test
    public void testFindConflictingBlockWithOverlapReturnsBlock() {
        ScheduledCourse first = buildCourse(WeekDay.LUNES, 8, 12);
        ScheduledCourse second = buildCourse(WeekDay.LUNES, 11, 13);

        boolean result = ScheduleValidation.findConflictingBlock(first, second).isPresent();

        assertTrue(result);
    }

    @Test
    public void testFindConflictingBlockWithAdjacentTimesReturnsEmpty() {
        ScheduledCourse first = buildCourse(WeekDay.LUNES, 8, 10);
        ScheduledCourse second = buildCourse(WeekDay.LUNES, 10, 12);

        boolean result = ScheduleValidation.findConflictingBlock(first, second).isPresent();

        assertFalse(result);
    }

    @Test
    public void testFindConflictingBlockOnDifferentDaysReturnsEmpty() {
        ScheduledCourse first = buildCourse(WeekDay.LUNES, 8, 12);
        ScheduledCourse second = buildCourse(WeekDay.MARTES, 8, 12);

        boolean result = ScheduleValidation.findConflictingBlock(first, second).isPresent();

        assertFalse(result);
    }

    private ScheduledCourse buildCourse(WeekDay day, int startHour, int endHour) {
        CourseSchedule block = new CourseSchedule(1, LocalTime.of(startHour, 0),
                LocalTime.of(endHour, 0));
        Course base = new Course();
        ScheduledCourse course = new ScheduledCourse();

        base.setStartDate(LocalDate.of(2026, 8, 1));
        base.setEndDate(LocalDate.of(2027, 1, 31));
        block.setDayOfWeek(day);
        course.setCourse(base);
        course.setSchedules(Arrays.asList(block));

        return course;
    }
}
