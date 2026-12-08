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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AttendanceStatus;
import mx.uv.sgps.model.pojo.Guard;
import mx.uv.sgps.model.pojo.GuardDetails;
import mx.uv.sgps.service.interfaces.IGuardDAO;

/**
 *
 * @author brian
 */
public class GuardDAO implements IGuardDAO {

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_GUARD_BASE_QUERY =
            "SELECT g.id, g.inscripcion_id, g.horario_curso_id, g.curso_id, "
            + "g.fecha, g.hora_inicio, g.hora_fin, g.registrado_por, "
            + "g.fecha_registro FROM GUARDIA g ";

    private static final String SELECT_DETAILS_BASE_QUERY =
            "SELECT g.id, g.inscripcion_id, g.horario_curso_id, g.curso_id, "
            + "g.fecha, g.hora_inicio, g.hora_fin, g.registrado_por, "
            + "g.fecha_registro, e.usuario_id AS estudiante_id, e.matricula, "
            + "CONCAT_WS(' ', u.nombre, u.apellido_paterno, u.apellido_materno) "
            + "AS nombre_estudiante, a.nombre AS area_nombre, c.nrc, "
            + "ee.nombre AS materia_nombre, s.estado AS asistencia_estado "
            + "FROM GUARDIA g "
            + "INNER JOIN INSCRIPCION i ON i.id = g.inscripcion_id "
            + "INNER JOIN ASIGNACION_AREA aa ON aa.id = i.asignacion_area_id "
            + "INNER JOIN ESTUDIANTE e ON e.usuario_id = aa.estudiante_id "
            + "INNER JOIN USUARIO u ON u.id = e.usuario_id "
            + "INNER JOIN AREA a ON a.id = i.area_id "
            + "INNER JOIN CURSO c ON c.id = g.curso_id "
            + "INNER JOIN EXPERIENCIA_EDUCATIVA ee ON ee.id = "
            + "c.experiencia_educativa_id "
            + "LEFT JOIN ASISTENCIA s ON s.guardia_id = g.id ";

    private static final String ORDER_BY_DATE =
            "ORDER BY g.fecha DESC, g.hora_inicio, u.apellido_paterno";

    private static final String INSERT_GUARD_QUERY =
            "INSERT INTO GUARDIA (inscripcion_id, horario_curso_id, curso_id, "
            + "fecha, hora_inicio, hora_fin, registrado_por) VALUES (?, ?, ?, ?, "
            + "?, ?, ?)";

    private static final String SELECT_GUARD_BY_ID_QUERY =
            SELECT_GUARD_BASE_QUERY + "WHERE g.id = ?";

    private static final String SELECT_DETAILS_BY_ID_QUERY =
            SELECT_DETAILS_BASE_QUERY + "WHERE g.id = ? FOR UPDATE";

    private static final String UPDATE_GUARD_QUERY =
            "UPDATE GUARDIA SET inscripcion_id = ?, horario_curso_id = ?, fecha = "
            + "?, hora_inicio = ?, hora_fin = ? WHERE id = ?";

    private static final String FIND_BY_ENROLLMENT_QUERY =
            SELECT_GUARD_BASE_QUERY
            + "WHERE g.inscripcion_id = ? ORDER BY g.fecha, g.hora_inicio";

    private static final String FIND_ALL_DETAILS_QUERY =
            SELECT_DETAILS_BASE_QUERY + ORDER_BY_DATE;

    private static final String FIND_DETAILS_BY_TUTOR_QUERY =
            SELECT_DETAILS_BASE_QUERY + "WHERE c.tutor_id = ? " + ORDER_BY_DATE;

    private static final String FIND_DETAILS_BY_STUDENT_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE aa.estudiante_id = ? AND i.estado = 'EN_CURSO' "
            + ORDER_BY_DATE;

    private static final String FIND_DETAILS_BY_COURSE_AND_DATE_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE g.curso_id = ? AND g.fecha = ? ORDER BY u.apellido_paterno, "
            + "u.apellido_materno, u.nombre, g.hora_inicio";

    private static final String COUNT_BY_COURSE_QUERY =
            "SELECT COUNT(*) FROM GUARDIA WHERE curso_id = ?";

    private static final String COUNT_BY_COURSE_SCHEDULE_QUERY =
            "SELECT COUNT(*) FROM GUARDIA WHERE horario_curso_id = ?";

    private static final String COUNT_OUTSIDE_DATES_QUERY =
            "SELECT COUNT(*) FROM GUARDIA WHERE curso_id = ? AND (fecha < ? OR "
            + "fecha > ?)";

    private static final String COUNT_OVERLAPPING_QUERY =
            "SELECT COUNT(*) FROM GUARDIA g INNER JOIN INSCRIPCION i ON i.id = "
            + "g.inscripcion_id INNER JOIN ASIGNACION_AREA aa ON aa.id = "
            + "i.asignacion_area_id WHERE aa.estudiante_id = ? AND g.fecha = ? "
            + "AND g.hora_inicio < ? AND g.hora_fin > ? AND g.id <> ?";

    private static final String COUNT_DUE_BY_ENROLLMENT_QUERY =
            "SELECT COUNT(*) FROM GUARDIA WHERE inscripcion_id = ? AND "
            + "(fecha < ? OR (fecha = ? AND hora_fin <= ?))";

    private static final String COUNT_DUE_WITHOUT_ATTENDANCE_QUERY =
            "SELECT COUNT(*) FROM GUARDIA g LEFT JOIN ASISTENCIA a ON "
            + "a.guardia_id = g.id WHERE g.inscripcion_id = ? AND a.guardia_id IS "
            + "NULL AND (g.fecha < ? OR (g.fecha = ? AND g.hora_fin <= ?))";

    private final Connection connection;

    public GuardDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(Guard guard) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_GUARD_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, guard.getEnrollmentId());
            statement.setInt(2, guard.getCourseScheduleId());
            statement.setInt(3, guard.getCourseId());
            statement.setDate(4, Date.valueOf(guard.getDate()));
            statement.setTime(5, Time.valueOf(guard.getStartTime()));
            statement.setTime(6, Time.valueOf(guard.getEndTime()));
            statement.setInt(7, guard.getRegisteredBy());

            if (statement.executeUpdate() != 1) {
                throw new SQLException("No se registró la guardia.");
            }

            return getGeneratedId(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al registrar la guardia.", exception);
        }
    }

    @Override
    public Optional<Guard> findById(int id) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_GUARD_BY_ID_QUERY)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(buildGuard(resultSet));
                }

                return Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar la guardia.", exception);
        }
    }

    @Override
    public Optional<GuardDetails> findDetailsById(int id) throws DataAccessException {
        List<GuardDetails> details = findDetails(SELECT_DETAILS_BY_ID_QUERY, id);

        return details.stream().findFirst();
    }

    @Override
    public int update(Guard guard) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_GUARD_QUERY)) {
            statement.setInt(1, guard.getEnrollmentId());
            statement.setInt(2, guard.getCourseScheduleId());
            statement.setDate(3, Date.valueOf(guard.getDate()));
            statement.setTime(4, Time.valueOf(guard.getStartTime()));
            statement.setTime(5, Time.valueOf(guard.getEndTime()));
            statement.setInt(6, guard.getId());

            if (statement.executeUpdate() > 0) {
                return SUCCESS;
            }

            return FAILURE;
        } catch (SQLException exception) {
            throw new DataAccessException("Error al actualizar la guardia.", exception);
        }
    }

    @Override
    public List<Guard> findByEnrollment(int enrollmentId) throws DataAccessException {
        List<Guard> guards = new ArrayList<>();

        try (PreparedStatement statement =
                connection.prepareStatement(FIND_BY_ENROLLMENT_QUERY)) {
            statement.setInt(1, enrollmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    guards.add(buildGuard(resultSet));
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar las guardias de la inscripción.", exception);
        }

        return guards;
    }

    @Override
    public List<GuardDetails> findAllDetails() throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(FIND_ALL_DETAILS_QUERY)) {
            return readDetails(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar las guardias.", exception);
        }
    }

    @Override
    public List<GuardDetails> findDetailsByTutor(int tutorId) throws DataAccessException {
        return findDetails(FIND_DETAILS_BY_TUTOR_QUERY, tutorId);
    }

    @Override
    public List<GuardDetails> findDetailsByStudent(int studentId)
            throws DataAccessException {
        return findDetails(FIND_DETAILS_BY_STUDENT_QUERY, studentId);
    }

    @Override
    public List<GuardDetails> findDetailsByCourseAndDate(int courseId, LocalDate date)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                FIND_DETAILS_BY_COURSE_AND_DATE_QUERY)) {
            statement.setInt(1, courseId);
            statement.setDate(2, Date.valueOf(date));

            return readDetails(statement);
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar las guardias del curso.", exception);
        }
    }

    @Override
    public int countByCourse(int courseId) throws DataAccessException {
        return count(COUNT_BY_COURSE_QUERY, courseId);
    }

    @Override
    public int countByCourseSchedule(int courseScheduleId) throws DataAccessException {
        return count(COUNT_BY_COURSE_SCHEDULE_QUERY, courseScheduleId);
    }

    @Override
    public int countOutsideDates(int courseId, LocalDate startDate, LocalDate endDate)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_OUTSIDE_DATES_QUERY)) {
            statement.setInt(1, courseId);
            statement.setDate(2, Date.valueOf(startDate));
            statement.setDate(3, Date.valueOf(endDate));

            return readCount(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al contar las guardias.", exception);
        }
    }

    @Override
    public int countOverlapping(int studentId, Guard guard) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_OVERLAPPING_QUERY)) {
            statement.setInt(1, studentId);
            statement.setDate(2, Date.valueOf(guard.getDate()));
            statement.setTime(3, Time.valueOf(guard.getEndTime()));
            statement.setTime(4, Time.valueOf(guard.getStartTime()));
            statement.setInt(5, guard.getId());

            return readCount(statement);
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al verificar el traslape de guardias.", exception);
        }
    }

    @Override
    public int countDueByEnrollment(int enrollmentId, LocalDateTime moment)
            throws DataAccessException {
        return countDue(COUNT_DUE_BY_ENROLLMENT_QUERY, enrollmentId, moment);
    }

    @Override
    public int countDueWithoutAttendance(int enrollmentId, LocalDateTime moment)
            throws DataAccessException {
        return countDue(COUNT_DUE_WITHOUT_ATTENDANCE_QUERY, enrollmentId, moment);
    }

    private int countDue(String query, int enrollmentId, LocalDateTime moment)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, enrollmentId);
            statement.setDate(2, Date.valueOf(moment.toLocalDate()));
            statement.setDate(3, Date.valueOf(moment.toLocalDate()));
            statement.setTime(4, Time.valueOf(moment.toLocalTime()));

            return readCount(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al contar las guardias.", exception);
        }
    }

    private int count(String query, int parameter) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, parameter);

            return readCount(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al contar las guardias.", exception);
        }
    }

    private int readCount(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();

            return resultSet.getInt(1);
        }
    }

    private List<GuardDetails> findDetails(String query, int parameter)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, parameter);

            return readDetails(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar las guardias.", exception);
        }
    }

    private List<GuardDetails> readDetails(PreparedStatement statement)
            throws SQLException {
        List<GuardDetails> details = new ArrayList<>();

        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                details.add(buildDetails(resultSet));
            }
        }

        if (details.isEmpty()) {
            return Collections.emptyList();
        }

        return details;
    }

    private int getGeneratedId(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }

            throw new SQLException("No se obtuvo el identificador generado.");
        }
    }

    private GuardDetails buildDetails(ResultSet resultSet) throws SQLException {
        GuardDetails details = new GuardDetails();

        details.setGuard(buildGuard(resultSet));
        details.setStudentId(resultSet.getInt("estudiante_id"));
        details.setEnrollmentNumber(resultSet.getString("matricula"));
        details.setStudentName(resultSet.getString("nombre_estudiante"));
        details.setAreaName(resultSet.getString("area_nombre"));
        details.setCourseCode(resultSet.getString("nrc"));
        details.setSubjectName(resultSet.getString("materia_nombre"));

        String attendanceStatus = resultSet.getString("asistencia_estado");

        if (attendanceStatus != null) {
            details.setAttendanceStatus(AttendanceStatus.valueOf(attendanceStatus));
        }

        return details;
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
