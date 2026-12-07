package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.RecordStatus;

public interface ICourseScheduleDAO {

    int create(CourseSchedule courseSchedule) throws DataAccessException;

    Optional<CourseSchedule> findById(int id) throws DataAccessException;

    List<CourseSchedule> findAll() throws DataAccessException;

    List<CourseSchedule> findByCourseId(int courseId) throws DataAccessException;

    List<CourseSchedule> findAllByCourseId(int courseId) throws DataAccessException;

    int updateStatus(int id, RecordStatus status) throws DataAccessException;
}
