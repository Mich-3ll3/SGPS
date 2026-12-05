package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.service.interfaces.ICourseDAO;

public class CourseDAO implements ICourseDAO {

    private static final Logger LOGGER =
            Logger.getLogger(CourseDAO.class.getName());
    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_QUERY =
            "INSERT INTO CURSO (nrc, seccion, experiencia_educativa_id, periodo_id, "
            + "area_id, tutor_id, fecha_inicio, fecha_fin, cupo) VALUES (?, ?, ?, ?, "
            + "?, ?, ?, ?, ?)";

    private static final String SELECT_BY_ID_QUERY =
            "SELECT id, nrc, seccion, experiencia_educativa_id, periodo_id, "
            + "area_id, tutor_id, fecha_inicio, fecha_fin, cupo, estado FROM CURSO "
            + "WHERE id = ?";

    private static final String SELECT_ALL_QUERY =
            "SELECT id, nrc, seccion, experiencia_educativa_id, periodo_id, "
            + "area_id, tutor_id, fecha_inicio, fecha_fin, cupo, estado FROM CURSO "
            + "ORDER BY id";

    private static final String EXISTS_NRC_PERIOD_QUERY =
            "SELECT id FROM CURSO WHERE nrc = ? AND periodo_id = ?";

    private static final String SELECT_TUTOR_DATES_QUERY =
            "SELECT id, nrc, seccion, experiencia_educativa_id, periodo_id, "
            + "area_id, tutor_id, fecha_inicio, fecha_fin, cupo, estado FROM CURSO "
            + "WHERE tutor_id = ? AND estado = 'ACTIVO' AND fecha_fin >= ? AND "
            + "fecha_inicio <= ?";

    private static final String LOCK_ACTIVE_DEPENDENCIES_QUERY =
            "SELECT u.id FROM TUTOR t "
            + "INNER JOIN USUARIO u ON t.usuario_id = u.id "
            + "INNER JOIN AREA a ON a.id = ? "
            + "INNER JOIN EXPERIENCIA_EDUCATIVA ee ON ee.id = ? "
            + "WHERE t.usuario_id = ? AND u.rol = 'TUTOR' "
            + "AND u.estado = 'ACTIVO' AND a.estado = 'ACTIVO' "
            + "AND ee.estado = 'ACTIVA' FOR UPDATE";

    @Override
    public int create(Course course) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(course, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al registrar curso.", exception);
        }
    }

    public int create(Course course, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_QUERY,
                        Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, course.getNrc());
            statement.setString(2, course.getSection());
            statement.setInt(3, course.getSubjectId());
            statement.setInt(4, course.getPeriodId());
            statement.setInt(5, course.getAreaId());
            statement.setInt(6, course.getTutorId());
            statement.setDate(7, Date.valueOf(course.getStartDate()));
            statement.setDate(8, Date.valueOf(course.getEndDate()));
            statement.setInt(9, course.getCapacity());
            int affectedRows = statement.executeUpdate();
            if (affectedRows > 0) {
                return getGeneratedId(statement);
            }
            return FAILURE;
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al registrar curso. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al registrar curso.", exception);
        }
    }

    @Override
    public Optional<Course> findById(int id) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findById(id, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar curso.", exception);
        }
    }

    public Optional<Course> findById(int id, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_ID_QUERY)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readOptional(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar curso. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar curso.", exception);
        }
    }

    @Override
    public List<Course> findAll()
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
    public int existsByNrcAndPeriod(String nrc, int periodId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return existsByNrcAndPeriod(nrc, periodId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al verificar clave del curso.", exception);
        }
    }

    public int existsByNrcAndPeriod(String nrc, int periodId, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(EXISTS_NRC_PERIOD_QUERY)) {
            statement.setString(1, nrc);
            statement.setInt(2, periodId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readExists(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al verificar clave del curso. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al verificar clave del curso.", exception);
        }
    }

    @Override
    public List<Course> findByTutorAndDates(int tutorId, LocalDate startDate, LocalDate endDate)
            throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                connection.prepareStatement(SELECT_TUTOR_DATES_QUERY)) {
            statement.setInt(1, tutorId);
            statement.setDate(2, Date.valueOf(startDate));
            statement.setDate(3, Date.valueOf(endDate));
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar cursos del tutor. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar cursos del tutor.", exception);
        }
    }

    public int lockActiveDependencies(Course course, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(LOCK_ACTIVE_DEPENDENCIES_QUERY)) {
            statement.setInt(1, course.getAreaId());
            statement.setInt(2, course.getSubjectId());
            statement.setInt(3, course.getTutorId());
            try (ResultSet resultSet = statement.executeQuery()) {
                return readExists(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al verificar datos activos. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al verificar datos activos.", exception);
        }
    }

    public List<Course> findByTutorAndDates(Course course, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_TUTOR_DATES_QUERY + " FOR UPDATE")) {
            statement.setInt(1, course.getTutorId());
            statement.setDate(2, Date.valueOf(course.getStartDate()));
            statement.setDate(3, Date.valueOf(course.getEndDate()));
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar cursos. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar cursos del tutor.", exception);
        }
    }

    private int getGeneratedId(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            } else {
                throw new SQLException("No se obtuvo el identificador generado.");
            }
        }
    }

    private int readExists(ResultSet resultSet) throws SQLException {
        if (resultSet.next()) {
            return SUCCESS;
        }
        return FAILURE;
    }

    private Optional<Course> readOptional(ResultSet resultSet) throws SQLException {
        if (resultSet.next()) {
            return Optional.of(buildCourse(resultSet));
        }
        return Optional.empty();
    }

    private List<Course> readAll(ResultSet resultSet) throws SQLException {
        List<Course> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(buildCourse(resultSet));
        }
        return values;
    }

    private Course buildCourse(ResultSet resultSet) throws SQLException {
        Course value = new Course();
        value.setId(resultSet.getInt("id"));
        value.setNrc(resultSet.getString("nrc"));
        value.setSection(resultSet.getString("seccion"));
        value.setSubjectId(resultSet.getInt("experiencia_educativa_id"));
        value.setPeriodId(resultSet.getInt("periodo_id"));
        value.setAreaId(resultSet.getInt("area_id"));
        value.setTutorId(resultSet.getInt("tutor_id"));
        value.setStartDate(resultSet.getDate("fecha_inicio").toLocalDate());
        value.setEndDate(resultSet.getDate("fecha_fin").toLocalDate());
        value.setCapacity(resultSet.getInt("cupo"));
        value.setStatus(RecordStatus.valueOf(resultSet.getString("estado")));
        return value;
    }
}
