package mx.uv.sgps.service.interfaces;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Guard;
import mx.uv.sgps.model.pojo.GuardDetails;

/**
 *
 * @author brian
 */
public interface IGuardDAO {

    int create(Guard guard) throws DataAccessException;

    Optional<Guard> findById(int id) throws DataAccessException;

    Optional<GuardDetails> findDetailsById(int id) throws DataAccessException;

    int update(Guard guard) throws DataAccessException;

    List<Guard> findByEnrollment(int enrollmentId) throws DataAccessException;

    List<GuardDetails> findAllDetails() throws DataAccessException;

    List<GuardDetails> findDetailsByTutor(int tutorId) throws DataAccessException;

    List<GuardDetails> findDetailsByStudent(int studentId) throws DataAccessException;

    List<GuardDetails> findDetailsByCourseAndDate(int courseId, LocalDate date)
            throws DataAccessException;

    int countByCourse(int courseId) throws DataAccessException;

    int countByCourseSchedule(int courseScheduleId) throws DataAccessException;

    int countOutsideDates(int courseId, LocalDate startDate, LocalDate endDate)
            throws DataAccessException;

    int countOverlapping(int studentId, Guard guard) throws DataAccessException;

    int countDueByEnrollment(int enrollmentId, LocalDateTime moment)
            throws DataAccessException;

    int countDueWithoutAttendance(int enrollmentId, LocalDateTime moment)
            throws DataAccessException;
}
