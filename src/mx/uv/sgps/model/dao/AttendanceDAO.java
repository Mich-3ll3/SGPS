package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Attendance;
import mx.uv.sgps.model.pojo.AttendanceStatus;
import mx.uv.sgps.service.interfaces.IAttendanceDAO;

/**
 *
 * @author brian
 */
public class AttendanceDAO implements IAttendanceDAO {

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_ATTENDANCE_BASE_QUERY =
            "SELECT a.guardia_id, a.estado, a.registrado_por, a.fecha_registro "
            + "FROM ASISTENCIA a ";

    private static final String INSERT_ATTENDANCE_QUERY =
            "INSERT INTO ASISTENCIA (guardia_id, estado, registrado_por) "
            + "VALUES (?, ?, ?)";

    private static final String SELECT_ATTENDANCE_BY_GUARD_QUERY =
            SELECT_ATTENDANCE_BASE_QUERY + "WHERE a.guardia_id = ?";

    private static final String UPDATE_ATTENDANCE_QUERY =
            "UPDATE ASISTENCIA SET estado = ?, registrado_por = ? WHERE guardia_id = ?";

    private static final String FIND_BY_ENROLLMENT_QUERY =
            SELECT_ATTENDANCE_BASE_QUERY
            + "INNER JOIN GUARDIA g ON g.id = a.guardia_id WHERE g.inscripcion_id "
            + "= ? ORDER BY a.guardia_id";

    private static final String COUNT_BY_ENROLLMENT_AND_STATUS_QUERY =
            "SELECT COUNT(*) FROM ASISTENCIA a INNER JOIN GUARDIA g ON g.id = "
            + "a.guardia_id WHERE g.inscripcion_id = ? AND a.estado = ?";

    private static final String COUNT_BY_COURSE_AND_DATE_QUERY =
            "SELECT COUNT(*) FROM ASISTENCIA a INNER JOIN GUARDIA g ON g.id = "
            + "a.guardia_id WHERE g.curso_id = ? AND g.fecha = ?";

    private final Connection connection;

    public AttendanceDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(Attendance attendance) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_ATTENDANCE_QUERY)) {
            statement.setInt(1, attendance.getGuardId());
            statement.setString(2, attendance.getStatus().name());
            statement.setInt(3, attendance.getRegisteredBy());

            if (statement.executeUpdate() > 0) {
                return SUCCESS;
            }

            return FAILURE;
        } catch (SQLException exception) {
            throw new DataAccessException("Error al registrar la asistencia.", exception);
        }
    }

    @Override
    public Optional<Attendance> findByGuard(int guardId) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ATTENDANCE_BY_GUARD_QUERY)) {
            statement.setInt(1, guardId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(buildAttendance(resultSet));
                }

                return Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar la asistencia.", exception);
        }
    }

    @Override
    public int update(Attendance attendance) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_ATTENDANCE_QUERY)) {
            statement.setString(1, attendance.getStatus().name());
            statement.setInt(2, attendance.getRegisteredBy());
            statement.setInt(3, attendance.getGuardId());

            if (statement.executeUpdate() > 0) {
                return SUCCESS;
            }

            return FAILURE;
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al actualizar la asistencia.", exception);
        }
    }

    @Override
    public List<Attendance> findByEnrollment(int enrollmentId) throws DataAccessException {
        List<Attendance> attendances = new ArrayList<>();

        try (PreparedStatement statement =
                connection.prepareStatement(FIND_BY_ENROLLMENT_QUERY)) {
            statement.setInt(1, enrollmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    attendances.add(buildAttendance(resultSet));
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar las asistencias de la inscripción.", exception);
        }

        if (attendances.isEmpty()) {
            return Collections.emptyList();
        }

        return attendances;
    }

    @Override
    public int countByEnrollmentAndStatus(int enrollmentId, AttendanceStatus status)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                COUNT_BY_ENROLLMENT_AND_STATUS_QUERY)) {
            statement.setInt(1, enrollmentId);
            statement.setString(2, status.name());

            return readCount(statement);
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al contar las asistencias de la inscripción.", exception);
        }
    }

    @Override
    public int countByCourseAndDate(int courseId, LocalDate date)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_BY_COURSE_AND_DATE_QUERY)) {
            statement.setInt(1, courseId);
            statement.setDate(2, Date.valueOf(date));

            return readCount(statement);
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al contar las asistencias del curso.", exception);
        }
    }

    private int readCount(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();

            return resultSet.getInt(1);
        }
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
