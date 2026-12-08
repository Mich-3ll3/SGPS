package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Student;

/**
 *
 * @author m1ch3
 */

public interface IStudentDAO {
    
    int create(Student student) throws DataAccessException;

    boolean existsByEnrollmentNumber(String enrollmentNumber) throws DataAccessException;

    List<Student> findAll() throws DataAccessException;

    List<Student> search(String searchTerm) throws DataAccessException;

    Optional<Student> findById(int userId) throws DataAccessException;

    int update(Student student) throws DataAccessException;
}