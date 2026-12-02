package mx.uv.sgps.service.interfaces;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Guard;

/**
 *
 * @author brian
 */
public interface IGuardDAO {

    int create(Guard guard) throws DataAccessException;

    Optional<Guard> findById(int id) throws DataAccessException;

    int update(Guard guard) throws DataAccessException;

    List<Guard> findByEnrollment(int enrollmentId) throws DataAccessException;

    List<Guard> findByCourseAndDate(int courseId, LocalDate date) throws DataAccessException;

    int countByEnrollment(int enrollmentId) throws DataAccessException;

    int countWithoutAttendance(int enrollmentId) throws DataAccessException;


    int delete(int id) throws DataAccessException;
}
