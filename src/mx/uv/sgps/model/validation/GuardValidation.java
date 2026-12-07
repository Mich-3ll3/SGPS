package mx.uv.sgps.model.validation;

import java.time.LocalDate;
import java.time.LocalTime;

import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.Guard;
import mx.uv.sgps.model.pojo.WeekDay;

/**
 *
 * @author brian
 */
public final class GuardValidation {

    private GuardValidation() {
    }

    public static boolean hasRequiredData(Guard guard) {
        return guard != null && guard.getEnrollmentId() > 0 && guard.getDate() != null
                && isValidTimeRange(guard.getStartTime(), guard.getEndTime());
    }

    public static boolean isValidTimeRange(LocalTime startTime, LocalTime endTime) {
        return startTime != null && endTime != null && startTime.isBefore(endTime)
                && startTime.getSecond() == 0 && endTime.getSecond() == 0;
    }

    public static boolean isWithinCourseDates(LocalDate date, Course course) {
        return !date.isBefore(course.getStartDate()) && !date.isAfter(course.getEndDate());
    }

    public static WeekDay getWeekDay(LocalDate date) {
        return WeekDay.values()[date.getDayOfWeek().getValue() - 1];
    }

    public static boolean fitsInSchedule(Guard guard, CourseSchedule block) {
        return getWeekDay(guard.getDate()) == block.getDayOfWeek()
                && !guard.getStartTime().isBefore(block.getStartTime())
                && !guard.getEndTime().isAfter(block.getEndTime());
    }
}
