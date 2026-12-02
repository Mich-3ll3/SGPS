package mx.uv.sgps.model.pojo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 *
 * @author brian
 */
public class Guard {

    private int id;
    private int enrollmentId;
    private int courseScheduleId;
    private int courseId;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private int registeredBy;
    private LocalDateTime registrationDate;

    public Guard() {
    }

    public Guard(int enrollmentId, LocalDate date, LocalTime startTime) {
        this.enrollmentId = enrollmentId;
        this.date = date;
        this.startTime = startTime;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(int enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public int getCourseScheduleId() {
        return courseScheduleId;
    }

    public void setCourseScheduleId(int courseScheduleId) {
        this.courseScheduleId = courseScheduleId;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public int getRegisteredBy() {
        return registeredBy;
    }

    public void setRegisteredBy(int registeredBy) {
        this.registeredBy = registeredBy;
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

}
