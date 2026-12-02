package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Guard;
import mx.uv.sgps.service.interfaces.IGuardDAO;

/**
 *
 * @author brian
 */
public class GuardDAO implements IGuardDAO {

    private static final Logger LOGGER =
            Logger.getLogger(GuardDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_GUARD_BASE_QUERY =
            "SELECT g.id, g.inscripcion_id, g.horario_curso_id, g.curso_id, "
            + "g.fecha, g.hora_inicio, g.hora_fin, g.registrado_por, "
            + "g.fecha_registro FROM GUARDIA g ";

    private static final String INSERT_GUARD_QUERY =
            "INSERT INTO GUARDIA (inscripcion_id, horario_curso_id, curso_id, "
            + "fecha, hora_inicio, hora_fin, registrado_por) VALUES (?, ?, ?, ?, "
            + "?, ?, ?)";

    private static final String SELECT_GUARD_BY_ID_QUERY =
            SELECT_GUARD_BASE_QUERY
            + "WHERE g.id = ?";

    private static final String UPDATE_GUARD_QUERY =
            "UPDATE GUARDIA SET horario_curso_id = ?, fecha = ?, hora_inicio = "
            + "?, hora_fin = ? WHERE id = ?";

    private static final String FIND_BY_ENROLLMENT_QUERY =
            SELECT_GUARD_BASE_QUERY
            + "WHERE g.inscripcion_id = ? ORDER BY g.fecha, g.hora_inicio";

    private static final String FIND_BY_COURSE_AND_DATE_QUERY =
            SELECT_GUARD_BASE_QUERY
            + "WHERE g.curso_id = ? AND g.fecha = ? ORDER BY g.fecha, g.hora_inicio";

    private static final String COUNT_BY_ENROLLMENT_QUERY =
            "SELECT COUNT(*) FROM GUARDIA WHERE inscripcion_id = ?";

    private static final String COUNT_WITHOUT_ATTENDANCE_QUERY =
            "SELECT COUNT(*) FROM GUARDIA g LEFT JOIN ASISTENCIA a ON "
            + "a.guardia_id = g.id WHERE g.inscripcion_id = ? AND a.guardia_id IS "
            + "NULL";

    private static final String DELETE_QUERY =
            "DELETE FROM GUARDIA WHERE id = ?";

    @Override
    public int create(Guard guard) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(guard, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar la guardia.", exception);

            throw new DataAccessException(
                    "Error al registrar la guardia.", exception);
        }
    }

    public int create(Guard guard, Connection connection) throws DataAccessException {
        int generatedId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_GUARD_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, guard.getEnrollmentId());
            statement.setInt(2, guard.getCourseScheduleId());
            statement.setInt(3, guard.getCourseId());
            statement.setDate(4, Date.valueOf(guard.getDate()));
            statement.setTime(5, Time.valueOf(guard.getStartTime()));
            statement.setTime(6, Time.valueOf(guard.getEndTime()));
            statement.setInt(7, guard.getRegisteredBy());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                generatedId = getGeneratedId(statement);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar la guardia.", exception);

            throw new DataAccessException(
                    "Error al registrar la guardia.", exception);
        }

        return generatedId;
    }

    @Override
    public Optional<Guard> findById(int id) throws DataAccessException {
        Optional<Guard> optionalGuard = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_GUARD_BY_ID_QUERY)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalGuard = buildOptionalGuard(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar la guardia.", exception);

            throw new DataAccessException(
                    "Error al consultar la guardia.", exception);
        }

        return optionalGuard;
    }

    @Override
    public int update(Guard guard) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return update(guard, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar la guardia.", exception);

            throw new DataAccessException(
                    "Error al actualizar la guardia.", exception);
        }
    }

    public int update(Guard guard, Connection connection) throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_GUARD_QUERY)) {
            statement.setInt(1, guard.getCourseScheduleId());
            statement.setDate(2, Date.valueOf(guard.getDate()));
            statement.setTime(3, Time.valueOf(guard.getStartTime()));
            statement.setTime(4, Time.valueOf(guard.getEndTime()));
            statement.setInt(5, guard.getId());

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar la guardia.", exception);

            throw new DataAccessException(
                    "Error al actualizar la guardia.", exception);
        }

        return result;
    }

    @Override
    public List<Guard> findByEnrollment(int enrollmentId) throws DataAccessException {
        List<Guard> guards = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_BY_ENROLLMENT_QUERY)) {
            statement.setInt(1, enrollmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    guards.add(buildGuard(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las guardias de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al consultar las guardias de la inscripción.", exception);
        }

        return guards;
    }

    @Override
    public List<Guard> findByCourseAndDate(int courseId, LocalDate date)
            throws DataAccessException {
        List<Guard> guards = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_BY_COURSE_AND_DATE_QUERY)) {
            statement.setInt(1, courseId);
            statement.setDate(2, Date.valueOf(date));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    guards.add(buildGuard(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las guardias del curso y fecha.", exception);

            throw new DataAccessException(
                    "Error al consultar las guardias del curso y fecha.", exception);
        }

        return guards;
    }

    @Override
    public int countByEnrollment(int enrollmentId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return countByEnrollment(enrollmentId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al contar las guardias de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al contar las guardias de la inscripción.", exception);
        }
    }

    public int countByEnrollment(int enrollmentId, Connection connection)
            throws DataAccessException {
        int total = 0;

        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_BY_ENROLLMENT_QUERY)) {
            statement.setInt(1, enrollmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    total = resultSet.getInt(1);
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al contar las guardias de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al contar las guardias de la inscripción.", exception);
        }

        return total;
    }

    @Override
    public int countWithoutAttendance(int enrollmentId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return countWithoutAttendance(enrollmentId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al contar las guardias sin asistencia.", exception);

            throw new DataAccessException(
                    "Error al contar las guardias sin asistencia.", exception);
        }
    }

    public int countWithoutAttendance(int enrollmentId, Connection connection)
            throws DataAccessException {
        int total = 0;

        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_WITHOUT_ATTENDANCE_QUERY)) {
            statement.setInt(1, enrollmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    total = resultSet.getInt(1);
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al contar las guardias sin asistencia.", exception);

            throw new DataAccessException(
                    "Error al contar las guardias sin asistencia.", exception);
        }

        return total;
    }

    @Override
    public int delete(int id) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return delete(id, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al eliminar la guardia.", exception);

            throw new DataAccessException(
                    "Error al eliminar la guardia.", exception);
        }
    }

    public int delete(int id, Connection connection) throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(DELETE_QUERY)) {
            statement.setInt(1, id);

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al eliminar la guardia.", exception);

            throw new DataAccessException(
                    "Error al eliminar la guardia.", exception);
        }

        return result;
    }

    private int getGeneratedId(PreparedStatement statement)
            throws SQLException {

        try (ResultSet resultSet = statement.getGeneratedKeys()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            } else {
                throw new SQLException(
                        "No se obtuvo el identificador generado.");
            }
        }
    }

    private Optional<Guard> buildOptionalGuard(ResultSet resultSet)
            throws SQLException {

        Optional<Guard> optionalGuard = Optional.empty();

        if (resultSet.next()) {
            optionalGuard = Optional.of(buildGuard(resultSet));
        }

        return optionalGuard;
    }

    private Guard buildGuard(ResultSet resultSet) throws SQLException {

        Guard guard = new Guard();

        guard.setId(resultSet.getInt("id"));
        guard.setEnrollmentId(resultSet.getInt("inscripcion_id"));
        guard.setCourseScheduleId(resultSet.getInt("horario_curso_id"));
        guard.setCourseId(resultSet.getInt("curso_id"));
        guard.setDate(resultSet.getDate("fecha").toLocalDate());
        guard.setStartTime(resultSet.getTime("hora_inicio").toLocalTime());
        guard.setEndTime(resultSet.getTime("hora_fin").toLocalTime());
        guard.setRegisteredBy(resultSet.getInt("registrado_por"));

        Timestamp registrationDate = resultSet.getTimestamp("fecha_registro");

        if (registrationDate != null) {
            guard.setRegistrationDate(registrationDate.toLocalDateTime());
        }

        return guard;
    }
}
