package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.RecordStatus;

/**
 *
 * @author brian
 */
public interface ICourseDetailsDAO {

    Optional<CourseDetails> findById(int id) throws DataAccessException;

    List<CourseDetails> search(String criterion, Optional<RecordStatus> status,
            int areaId)
            throws DataAccessException;

    List<CourseDetails> findActive() throws DataAccessException;

    List<CourseDetails> findActiveByArea(int areaId) throws DataAccessException;

    List<CourseDetails> findActiveByTutor(int tutorId) throws DataAccessException;

    List<CourseDetails> findActiveByInactiveTutors() throws DataAccessException;

    List<CourseDetails> findActiveByStudent(int studentId) throws DataAccessException;
}
