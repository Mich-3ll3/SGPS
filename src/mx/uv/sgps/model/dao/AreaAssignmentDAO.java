package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AreaAssignment;
import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.StudentAreaSummary;
import mx.uv.sgps.service.interfaces.IAreaAssignmentDAO;

/**
 *
 * @author brian
 */
public class AreaAssignmentDAO implements IAreaAssignmentDAO {

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_AREA_ASSIGNMENT_BASE_QUERY =
            "SELECT aa.id, aa.estudiante_id, aa.area_id, aa.fecha_inicio, "
            + "aa.fecha_fin, aa.asignado_por, aa.cerrado_por, aa.motivo_cierre, "
            + "aa.comentario_asignacion FROM ASIGNACION_AREA aa ";

    private static final String INSERT_AREA_ASSIGNMENT_QUERY =
            "INSERT INTO ASIGNACION_AREA (estudiante_id, area_id, asignado_por, "
            + "comentario_asignacion) VALUES (?, ?, ?, ?)";

    private static final String SELECT_AREA_ASSIGNMENT_BY_ID_QUERY =
            SELECT_AREA_ASSIGNMENT_BASE_QUERY
            + "WHERE aa.id = ?";

    private static final String FIND_CURRENT_BY_STUDENT_QUERY =
            SELECT_AREA_ASSIGNMENT_BASE_QUERY
            + "WHERE aa.estudiante_id = ? AND aa.fecha_fin IS NULL";

    private static final String LOCK_CURRENT_BY_STUDENT_QUERY =
            FIND_CURRENT_BY_STUDENT_QUERY + " FOR UPDATE";

    private static final String FIND_BY_STUDENT_QUERY =
            SELECT_AREA_ASSIGNMENT_BASE_QUERY
            + "WHERE aa.estudiante_id = ? ORDER BY aa.fecha_inicio DESC, aa.id DESC";

    private static final String SEARCH_ACTIVE_STUDENTS_QUERY =
            "SELECT u.id, u.correo_institucional, u.nombre, u.apellido_paterno, "
            + "u.apellido_materno, u.rol, u.estado, u.intentos_fallidos, "
            + "u.bloqueado_hasta, u.fecha_registro, e.matricula, "
            + "e.institucion_educativa, aa.id AS asignacion_id, "
            + "a.id AS area_id, a.nombre AS area_nombre FROM ESTUDIANTE e "
            + "INNER JOIN USUARIO u ON u.id = e.usuario_id "
            + "LEFT JOIN ASIGNACION_AREA aa ON aa.estudiante_id = e.usuario_id "
            + "AND aa.fecha_fin IS NULL LEFT JOIN AREA a ON a.id = aa.area_id "
            + "WHERE u.estado = 'ACTIVO' AND (e.matricula LIKE ? OR "
            + "CONCAT_WS(' ', u.nombre, u.apellido_paterno, u.apellido_materno) "
            + "LIKE ?) ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String COUNT_CURRENT_BY_AREA_QUERY =
            "SELECT COUNT(*) FROM ASIGNACION_AREA WHERE area_id = ? AND "
            + "fecha_fin IS NULL";

    private static final String CLOSE_QUERY =
            "UPDATE ASIGNACION_AREA SET fecha_fin = CURRENT_TIMESTAMP, "
            + "cerrado_por = ?, motivo_cierre = ? WHERE id = ? AND fecha_fin IS "
            + "NULL";

    private final Connection connection;

    public AreaAssignmentDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(AreaAssignment areaAssignment) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_AREA_ASSIGNMENT_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, areaAssignment.getStudentId());
            statement.setInt(2, areaAssignment.getAreaId());
            statement.setInt(3, areaAssignment.getAssignedBy());
            statement.setString(4, areaAssignment.getComment());

            if (statement.executeUpdate() != 1) {
                throw new SQLException("No se registró la asignación de área.");
            }

            return getGeneratedId(statement);
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al registrar la asignación de área.", exception);
        }
    }

    @Override
    public Optional<AreaAssignment> findById(int id) throws DataAccessException {
        return findOne(SELECT_AREA_ASSIGNMENT_BY_ID_QUERY, id);
    }

    @Override
    public Optional<AreaAssignment> findCurrentByStudent(int studentId)
            throws DataAccessException {
        return findOne(FIND_CURRENT_BY_STUDENT_QUERY, studentId);
    }

    @Override
    public Optional<AreaAssignment> lockCurrentByStudent(int studentId)
            throws DataAccessException {
        return findOne(LOCK_CURRENT_BY_STUDENT_QUERY, studentId);
    }

    @Override
    public List<AreaAssignment> findByStudent(int studentId) throws DataAccessException {
        List<AreaAssignment> areaAssignments = new ArrayList<>();

        try (PreparedStatement statement =
                connection.prepareStatement(FIND_BY_STUDENT_QUERY)) {
            statement.setInt(1, studentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    areaAssignments.add(buildAreaAssignment(resultSet));
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar el historial de asignaciones.", exception);
        }

        return areaAssignments;
    }

    @Override
    public List<StudentAreaSummary> searchActiveStudents(String searchTerm)
            throws DataAccessException {
        List<StudentAreaSummary> summaries = new ArrayList<>();
        String searchPattern = "%" + searchTerm + "%";

        try (PreparedStatement statement =
                connection.prepareStatement(SEARCH_ACTIVE_STUDENTS_QUERY)) {
            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    summaries.add(buildSummary(resultSet));
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar los estudiantes activos.", exception);
        }

        if (summaries.isEmpty()) {
            return Collections.emptyList();
        }

        return summaries;
    }

    @Override
    public int countCurrentByArea(int areaId) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_CURRENT_BY_AREA_QUERY)) {
            statement.setInt(1, areaId);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();

                return resultSet.getInt(1);
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al contar las asignaciones vigentes del área.", exception);
        }
    }

    @Override
    public int close(AreaAssignment areaAssignment) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(CLOSE_QUERY)) {
            if (areaAssignment.getClosedBy() != null) {
                statement.setInt(1, areaAssignment.getClosedBy());
            } else {
                statement.setNull(1, Types.INTEGER);
            }

            statement.setString(2, areaAssignment.getClosureReason());
            statement.setInt(3, areaAssignment.getId());

            if (statement.executeUpdate() > 0) {
                return SUCCESS;
            }

            return FAILURE;
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al cerrar la asignación de área.", exception);
        }
    }

    private Optional<AreaAssignment> findOne(String query, int parameter)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, parameter);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(buildAreaAssignment(resultSet));
                }

                return Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar la asignación de área.", exception);
        }
    }

    private int getGeneratedId(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }

            throw new SQLException("No se obtuvo el identificador generado.");
        }
    }

    private StudentAreaSummary buildSummary(ResultSet resultSet) throws SQLException {
        Student student = new Student();

        student.setUserId(resultSet.getInt("id"));
        student.setEnrollmentNumber(resultSet.getString("matricula"));
        student.setEducationalInstitution(resultSet.getString("institucion_educativa"));
        student.setUser(UserDAO.buildUser(resultSet));

        StudentAreaSummary summary = new StudentAreaSummary();

        summary.setStudent(student);

        int assignmentId = resultSet.getInt("asignacion_id");

        if (!resultSet.wasNull()) {
            summary.setAssignmentId(assignmentId);
            summary.setAreaId(resultSet.getInt("area_id"));
            summary.setAreaName(resultSet.getString("area_nombre"));
        }

        return summary;
    }

    private AreaAssignment buildAreaAssignment(ResultSet resultSet) throws SQLException {
        AreaAssignment areaAssignment = new AreaAssignment();

        areaAssignment.setId(resultSet.getInt("id"));
        areaAssignment.setStudentId(resultSet.getInt("estudiante_id"));
        areaAssignment.setAreaId(resultSet.getInt("area_id"));
        areaAssignment.setAssignedBy(resultSet.getInt("asignado_por"));
        areaAssignment.setClosureReason(resultSet.getString("motivo_cierre"));
        areaAssignment.setComment(resultSet.getString("comentario_asignacion"));

        Timestamp startDate = resultSet.getTimestamp("fecha_inicio");

        if (startDate != null) {
            areaAssignment.setStartDate(startDate.toLocalDateTime());
        }

        Timestamp endDate = resultSet.getTimestamp("fecha_fin");

        if (endDate != null) {
            areaAssignment.setEndDate(endDate.toLocalDateTime());
        }

        int closedBy = resultSet.getInt("cerrado_por");

        if (!resultSet.wasNull()) {
            areaAssignment.setClosedBy(closedBy);
        }

        return areaAssignment;
    }
}
