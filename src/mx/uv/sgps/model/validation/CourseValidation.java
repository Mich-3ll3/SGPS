package mx.uv.sgps.model.validation;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;
import java.util.List;

import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;

public final class CourseValidation {
    private CourseValidation() { }

    public static boolean isValidCode(String code) {
        return code != null && code.matches("[A-Za-z0-9_-]{1,15}");
    }

    public static boolean isValidPeriod(String code) {
        return code != null && code.matches("[1-9][0-9]{3}(01|51)")
                && Integer.parseInt(code.substring(0, 4)) > 1000;
    }

    public static LocalDate periodStart(String code) {
        int year = Integer.parseInt(code.substring(0, 4));
        if (code.endsWith("01")) {
            return LocalDate.of(year - 1, 8, 1);
        }
        return LocalDate.of(year, 2, 1);
    }

    public static LocalDate periodEnd(String code) {
        int year = Integer.parseInt(code.substring(0, 4));
        if (code.endsWith("01")) {
            return LocalDate.of(year, 1, 31);
        }
        return LocalDate.of(year, 7, 31);
    }

    public static boolean areValidDates(Course course, String code) {
        if (!isValidPeriod(code) || course.getStartDate() == null
                || course.getEndDate() == null) {
            return false;
        }
        return !course.getStartDate().isAfter(course.getEndDate())
                && !course.getStartDate().isBefore(periodStart(code))
                && !course.getEndDate().isAfter(periodEnd(code));
    }

    public static boolean isValidSchedule(CourseSchedule block) {
        return block != null && block.getDayOfWeek() != null
                && block.getStartTime() != null && block.getEndTime() != null
                && block.getStartTime().isBefore(block.getEndTime())
                && block.getStartTime().getSecond() == 0 && block.getEndTime().getSecond() == 0
                && block.getStartTime().getNano() == 0 && block.getEndTime().getNano() == 0;
    }

    public static boolean overlaps(CourseSchedule first, CourseSchedule second) {
        return first.getDayOfWeek() == second.getDayOfWeek()
                && first.getStartTime().isBefore(second.getEndTime())
                && second.getStartTime().isBefore(first.getEndTime());
    }

    public static boolean areValidSchedules(List<CourseSchedule> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return false;
        }
        for (int index = 0; index < blocks.size(); index++) {
            if (!isValidSchedule(blocks.get(index))) {
                return false;
            }
            for (int previous = 0; previous < index; previous++) {
                if (overlaps(blocks.get(index), blocks.get(previous))) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean occursDuringBothCourses(Course first, Course second,
            CourseSchedule block) {
        LocalDate start = first.getStartDate();
        if (second.getStartDate().isAfter(start)) {
            start = second.getStartDate();
        }
        LocalDate end = first.getEndDate();
        if (second.getEndDate().isBefore(end)) {
            end = second.getEndDate();
        }
        DayOfWeek day = DayOfWeek.of(block.getDayOfWeek().ordinal() + 1);
        return !start.with(TemporalAdjusters.nextOrSame(day)).isAfter(end);
    }
}
