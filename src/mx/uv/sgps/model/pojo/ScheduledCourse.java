package mx.uv.sgps.model.pojo;

import java.util.List;

/**
 *
 * @author brian
 */
public class ScheduledCourse {

    private Course course;
    private List<CourseSchedule> schedules;

    public ScheduledCourse() {
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public List<CourseSchedule> getSchedules() {
        return schedules;
    }

    public void setSchedules(List<CourseSchedule> schedules) {
        this.schedules = schedules;
    }
}
