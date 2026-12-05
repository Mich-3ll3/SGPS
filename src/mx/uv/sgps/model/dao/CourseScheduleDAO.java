package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.WeekDay;
import mx.uv.sgps.service.interfaces.ICourseScheduleDAO;

public class CourseScheduleDAO implements ICourseScheduleDAO {

    private static final Logger LOGGER =
            Logger.getLogger(CourseScheduleDAO.class.getName());
    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_QUERY =
            "INSERT INTO HORARIO_CURSO (curso_id, dia_semana, hora_inicio, "
            + "hora_fin) VALUES (?, ?, ?, ?)";

    private static final String SELECT_BY_ID_QUERY =
            "SELECT id, curso_id, dia_semana, hora_inicio, hora_fin, estado FROM "
            + "HORARIO_CURSO WHERE id = ?";

    private static final String SELECT_ALL_QUERY =
            "SELECT id, curso_id, dia_semana, hora_inicio, hora_fin, estado FROM "
            + "HORARIO_CURSO ORDER BY id";

    private static final String SELECT_BY_COURSE_QUERY =
            "SELECT id, curso_id, dia_semana, hora_inicio, hora_fin, estado FROM "
            + "HORARIO_CURSO WHERE curso_id = ? AND estado = 'ACTIVO' ORDER BY "
            + "dia_semana, hora_inicio";

    @Override
    public int create(CourseSchedule courseSchedule) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(courseSchedule, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al registrar horario del curso.", exception);
        }
    }

    public int create(CourseSchedule courseSchedule, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_QUERY)) {
            statement.setInt(1, courseSchedule.getCourseId());
            statement.setString(2, courseSchedule.getDayOfWeek().name());
            statement.setTime(3, Time.valueOf(courseSchedule.getStartTime()));
            statement.setTime(4, Time.valueOf(courseSchedule.getEndTime()));
            int affectedRows = statement.executeUpdate();
            if (affectedRows > 0) {
                return SUCCESS;
            }
            return FAILURE;
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al registrar horario del curso. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al registrar horario del curso.", exception);
        }
    }

    @Override
    public Optional<CourseSchedule> findById(int id) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findById(id, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar horario del curso.", exception);
        }
    }

    public Optional<CourseSchedule> findById(int id, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_ID_QUERY)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readOptional(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar horario del curso. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar horario del curso.", exception);
        }
    }

    @Override
    public List<CourseSchedule> findAll()
            throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                connection.prepareStatement(SELECT_ALL_QUERY)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar registros. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar registros.", exception);
        }
    }

    @Override
    public List<CourseSchedule> findByCourseId(int courseId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findByCourseId(courseId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar horarios.", exception);
        }
    }

    public List<CourseSchedule> findByCourseId(int courseId, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_COURSE_QUERY + " FOR UPDATE")) {
            statement.setInt(1, courseId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar horarios. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar horarios.", exception);
        }
    }

    private Optional<CourseSchedule> readOptional(ResultSet resultSet) throws SQLException {
        if (resultSet.next()) {
            return Optional.of(buildCourseSchedule(resultSet));
        }
        return Optional.empty();
    }

    private List<CourseSchedule> readAll(ResultSet resultSet) throws SQLException {
        List<CourseSchedule> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(buildCourseSchedule(resultSet));
        }
        return values;
    }

    private CourseSchedule buildCourseSchedule(ResultSet resultSet) throws SQLException {
        CourseSchedule value = new CourseSchedule();
        value.setId(resultSet.getInt("id"));
        value.setCourseId(resultSet.getInt("curso_id"));
        value.setDayOfWeek(WeekDay.valueOf(resultSet.getString("dia_semana")));
        value.setStartTime(resultSet.getTime("hora_inicio").toLocalTime());
        value.setEndTime(resultSet.getTime("hora_fin").toLocalTime());
        value.setStatus(RecordStatus.valueOf(resultSet.getString("estado")));
        return value;
    }
}
