package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Enrollment;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.EnrollmentStatus;

/**
 *
 * @author brian
 */
public interface IEnrollmentDAO {

    int create(Enrollment enrollment) throws DataAccessException;

    Optional<Enrollment> findById(int id) throws DataAccessException;

    Optional<EnrollmentDetails> findDetailsById(int id) throws DataAccessException;

    List<Enrollment> findByCourse(int courseId) throws DataAccessException;

    List<Enrollment> findByAreaAssignment(int areaAssignmentId) throws DataAccessException;

    List<Enrollment> findByStudent(int studentId) throws DataAccessException;

    List<Enrollment> findActiveByStudent(int studentId) throws DataAccessException;

    List<EnrollmentDetails> findDetailsByCourse(int courseId) throws DataAccessException;

    List<EnrollmentDetails> findActiveDetailsByCourse(int courseId)
            throws DataAccessException;

    int countActiveByCourse(int courseId) throws DataAccessException;

    int countByStudentAndCourse(int studentId, int courseId) throws DataAccessException;

    int countByStudentAndPeriod(int studentId, int periodId) throws DataAccessException;

    int countAttempts(int studentId, int educationalExperienceId) throws DataAccessException;

    int countApprovedAttempts(int studentId, int educationalExperienceId)
            throws DataAccessException;

    int updateStatus(int id, EnrollmentStatus status) throws DataAccessException;

    int updateGrade(Enrollment enrollment) throws DataAccessException;

    int cancelActiveByAreaAssignment(int areaAssignmentId, EnrollmentStatus status)
            throws DataAccessException;
}
