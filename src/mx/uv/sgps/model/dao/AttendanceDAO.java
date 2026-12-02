package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Attendance;
import mx.uv.sgps.model.pojo.AttendanceStatus;
import mx.uv.sgps.service.interfaces.IAttendanceDAO;

/**
 *
 * @author brian
 */
public class AttendanceDAO implements IAttendanceDAO {

    private static final Logger LOGGER =
            Logger.getLogger(AttendanceDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_ATTENDANCE_BASE_QUERY =
            "SELECT a.guardia_id, a.estado, a.registrado_por, a.fecha_registro "
            + "FROM ASISTENCIA a ";

    private static final String INSERT_ATTENDANCE_QUERY =
            "INSERT INTO ASISTENCIA (guardia_id, estado, registrado_por) "
            + "VALUES (?, ?, ?)";

    private static final String SELECT_ATTENDANCE_BY_ID_QUERY =
            SELECT_ATTENDANCE_BASE_QUERY
            + "WHERE a.guardia_id = ?";

    private static final String UPDATE_ATTENDANCE_QUERY =
            "UPDATE ASISTENCIA SET estado = ?, registrado_por = ? WHERE guardia_id = ?";

    private static final String FIND_BY_ENROLLMENT_QUERY =
            SELECT_ATTENDANCE_BASE_QUERY
            + "INNER JOIN GUARDIA g ON g.id = a.guardia_id WHERE g.inscripcion_id "
            + "= ? ORDER BY a.guardia_id";

    private static final String COUNT_BY_ENROLLMENT_AND_STATUS_QUERY =
            "SELECT COUNT(*) FROM ASISTENCIA a INNER JOIN GUARDIA g ON g.id = "
            + "a.guardia_id WHERE g.inscripcion_id = ? AND a.estado = ?";

    @Override
    public int create(Attendance attendance) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(attendance, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar la asistencia.", exception);

            throw new DataAccessException(
                    "Error al registrar la asistencia.", exception);
        }
    }

    public int create(Attendance attendance, Connection connection) throws DataAccessException {
        int generatedId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_ATTENDANCE_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, attendance.getGuardId());
            statement.setString(2, attendance.getStatus().name());
            statement.setInt(3, attendance.getRegisteredBy());

            if (statement.executeUpdate() > 0) {
                generatedId = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar la asistencia.", exception);

            throw new DataAccessException(
                    "Error al registrar la asistencia.", exception);
        }

        return generatedId;
    }

    @Override
    public Optional<Attendance> findByGuard(int guardId) throws DataAccessException {
        Optional<Attendance> optionalAttendance = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_ATTENDANCE_BY_ID_QUERY)) {
            statement.setInt(1, guardId);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalAttendance = buildOptionalAttendance(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar la asistencia.", exception);

            throw new DataAccessException(
                    "Error al consultar la asistencia.", exception);
        }

        return optionalAttendance;
    }

    @Override
    public int update(Attendance attendance) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return update(attendance, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar la asistencia.", exception);

            throw new DataAccessException(
                    "Error al actualizar la asistencia.", exception);
        }
    }

    public int update(Attendance attendance, Connection connection) throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_ATTENDANCE_QUERY)) {
            statement.setString(1, attendance.getStatus().name());
            statement.setInt(2, attendance.getRegisteredBy());
            statement.setInt(3, attendance.getGuardId());

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar la asistencia.", exception);

            throw new DataAccessException(
                    "Error al actualizar la asistencia.", exception);
        }

        return result;
    }

    @Override
    public List<Attendance> findByEnrollment(int enrollmentId) throws DataAccessException {
        List<Attendance> attendances = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_BY_ENROLLMENT_QUERY)) {
            statement.setInt(1, enrollmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    attendances.add(buildAttendance(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las asistencias de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al consultar las asistencias de la inscripción.", exception);
        }

        return attendances;
    }

    @Override
    public int countByEnrollmentAndStatus(int enrollmentId, AttendanceStatus status)
            throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return countByEnrollmentAndStatus(enrollmentId, status, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al contar las asistencias de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al contar las asistencias de la inscripción.", exception);
        }
    }

    public int countByEnrollmentAndStatus(
            int enrollmentId,
            AttendanceStatus status,
            Connection connection)
            throws DataAccessException {
        int total = 0;

        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_BY_ENROLLMENT_AND_STATUS_QUERY)) {
            statement.setInt(1, enrollmentId);
            statement.setString(2, status.name());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    total = resultSet.getInt(1);
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al contar las asistencias de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al contar las asistencias de la inscripción.", exception);
        }

        return total;
    }

    private Optional<Attendance> buildOptionalAttendance(ResultSet resultSet)
            throws SQLException {

        Optional<Attendance> optionalAttendance = Optional.empty();

        if (resultSet.next()) {
            optionalAttendance = Optional.of(buildAttendance(resultSet));
        }

        return optionalAttendance;
    }

    private Attendance buildAttendance(ResultSet resultSet) throws SQLException {

        Attendance attendance = new Attendance();

        attendance.setGuardId(resultSet.getInt("guardia_id"));
        attendance.setStatus(AttendanceStatus.valueOf(resultSet.getString("estado")));
        attendance.setRegisteredBy(resultSet.getInt("registrado_por"));

        Timestamp registrationDate = resultSet.getTimestamp("fecha_registro");

        if (registrationDate != null) {
            attendance.setRegistrationDate(registrationDate.toLocalDateTime());
        }

        return attendance;
    }
}