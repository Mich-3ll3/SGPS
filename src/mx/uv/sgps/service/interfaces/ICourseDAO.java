package mx.uv.sgps.service.interfaces;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Course;

public interface ICourseDAO {

    int create(Course course) throws DataAccessException;

    Optional<Course> findById(int id) throws DataAccessException;

    List<Course> findAll() throws DataAccessException;

    int existsByNrcAndPeriod(String nrc, int periodId) throws DataAccessException;

    List<Course> findByTutorAndDates(int tutorId, LocalDate startDate, LocalDate endDate) throws DataAccessException;
    
    int lockActiveDependencies(Course course) throws DataAccessException;

    boolean lockActiveSubject(int id) throws DataAccessException;
}
