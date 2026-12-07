package mx.uv.sgps.service.interfaces;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Attendance;
import mx.uv.sgps.model.pojo.AttendanceStatus;

/**
 *
 * @author brian
 */
public interface IAttendanceDAO {

    int create(Attendance attendance) throws DataAccessException;

    Optional<Attendance> findByGuard(int guardId) throws DataAccessException;

    int update(Attendance attendance) throws DataAccessException;

    List<Attendance> findByEnrollment(int enrollmentId) throws DataAccessException;

    int countByEnrollmentAndStatus(int enrollmentId, AttendanceStatus status)
            throws DataAccessException;

    int countByCourseAndDate(int courseId, LocalDate date) throws DataAccessException;
}
