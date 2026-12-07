package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AreaAssignment;
import mx.uv.sgps.model.pojo.StudentAreaSummary;

/**
 *
 * @author brian
 */
public interface IAreaAssignmentDAO {

    int create(AreaAssignment areaAssignment) throws DataAccessException;

    Optional<AreaAssignment> findById(int id) throws DataAccessException;

    Optional<AreaAssignment> findCurrentByStudent(int studentId) throws DataAccessException;

    Optional<AreaAssignment> lockCurrentByStudent(int studentId) throws DataAccessException;

    List<AreaAssignment> findByStudent(int studentId) throws DataAccessException;

    List<StudentAreaSummary> searchActiveStudents(String searchTerm) throws DataAccessException;

    int countCurrentByArea(int areaId) throws DataAccessException;

    int close(AreaAssignment areaAssignment) throws DataAccessException;
}
