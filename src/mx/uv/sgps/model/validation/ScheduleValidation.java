package mx.uv.sgps.model.validation;

import java.util.Optional;

import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.ScheduledCourse;

/**
 *
 * @author brian
 */
public final class ScheduleValidation {

    private ScheduleValidation() {
    }

    public static Optional<CourseSchedule> findConflictingBlock(ScheduledCourse first,
            ScheduledCourse second) {
        Course firstCourse = first.getCourse();
        Course secondCourse = second.getCourse();

        for (CourseSchedule firstBlock : first.getSchedules()) {
            for (CourseSchedule secondBlock : second.getSchedules()) {
                if (CourseValidation.overlaps(firstBlock, secondBlock)
                        && CourseValidation.occursDuringBothCourses(
                                firstCourse, secondCourse, firstBlock)) {
                    return Optional.of(secondBlock);
                }
            }
        }

        return Optional.empty();
    }
}
