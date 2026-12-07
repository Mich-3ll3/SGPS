package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Enrollment;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.EnrollmentStatus;
import mx.uv.sgps.service.interfaces.IEnrollmentDAO;

/**
 *
 * @author brian
 */
public class EnrollmentDAO implements IEnrollmentDAO {

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_ENROLLMENT_BASE_QUERY =
            "SELECT i.id, i.asignacion_area_id, i.curso_id, i.area_id, "
            + "i.fecha_inscripcion, i.estado, i.calificacion, "
            + "i.comentario_calificacion, i.calificado_por, i.fecha_calificacion "
            + "FROM INSCRIPCION i ";

    private static final String SELECT_DETAILS_BASE_QUERY =
            "SELECT i.id, i.asignacion_area_id, i.curso_id, i.area_id, "
            + "i.fecha_inscripcion, i.estado, i.calificacion, "
            + "i.comentario_calificacion, i.calificado_por, i.fecha_calificacion, "
            + "e.usuario_id AS estudiante_id, e.matricula, "
            + "CONCAT_WS(' ', u.nombre, u.apellido_paterno, u.apellido_materno) "
            + "AS nombre_estudiante FROM INSCRIPCION i "
            + "INNER JOIN ASIGNACION_AREA aa ON aa.id = i.asignacion_area_id "
            + "INNER JOIN ESTUDIANTE e ON e.usuario_id = aa.estudiante_id "
            + "INNER JOIN USUARIO u ON u.id = e.usuario_id ";

    private static final String INSERT_ENROLLMENT_QUERY =
            "INSERT INTO INSCRIPCION (asignacion_area_id, curso_id, area_id, "
            + "estado, tipo_inscripcion) VALUES (?, ?, ?, ?, ?)";

    private static final String SELECT_ENROLLMENT_BY_ID_QUERY =
            SELECT_ENROLLMENT_BASE_QUERY + "WHERE i.id = ?";

    private static final String SELECT_DETAILS_BY_ID_QUERY =
            SELECT_DETAILS_BASE_QUERY + "WHERE i.id = ?";

    private static final String FIND_BY_COURSE_QUERY =
            SELECT_ENROLLMENT_BASE_QUERY
            + "WHERE i.curso_id = ? ORDER BY i.fecha_inscripcion DESC, i.id DESC";

    private static final String FIND_BY_AREA_ASSIGNMENT_QUERY =
            SELECT_ENROLLMENT_BASE_QUERY
            + "WHERE i.asignacion_area_id = ? ORDER BY i.fecha_inscripcion DESC, "
            + "i.id DESC";

    private static final String FIND_BY_STUDENT_QUERY =
            SELECT_ENROLLMENT_BASE_QUERY
            + "INNER JOIN ASIGNACION_AREA aa ON aa.id = i.asignacion_area_id WHERE "
            + "aa.estudiante_id = ? ORDER BY i.fecha_inscripcion DESC, i.id DESC";

    private static final String FIND_ACTIVE_BY_STUDENT_QUERY =
            SELECT_ENROLLMENT_BASE_QUERY
            + "INNER JOIN ASIGNACION_AREA aa ON aa.id = i.asignacion_area_id WHERE "
            + "aa.estudiante_id = ? AND i.estado = 'EN_CURSO' ORDER BY "
            + "i.fecha_inscripcion DESC, i.id DESC";

    private static final String FIND_DETAILS_BY_COURSE_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE i.curso_id = ? AND i.estado IN ('EN_CURSO', 'APROBADO', "
            + "'NO_APROBADO') ORDER BY u.apellido_paterno, u.apellido_materno, "
            + "u.nombre";

    private static final String FIND_ACTIVE_DETAILS_BY_COURSE_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE i.curso_id = ? AND i.estado = 'EN_CURSO' ORDER BY "
            + "u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String COUNT_ACTIVE_BY_COURSE_QUERY =
            "SELECT COUNT(*) FROM INSCRIPCION WHERE curso_id = ? AND estado = "
            + "'EN_CURSO'";

    private static final String COUNT_BY_STUDENT_AND_COURSE_QUERY =
            "SELECT COUNT(*) FROM INSCRIPCION i INNER JOIN ASIGNACION_AREA aa ON "
            + "aa.id = i.asignacion_area_id WHERE aa.estudiante_id = ? AND "
            + "i.curso_id = ? AND i.estado IN ('EN_CURSO', 'APROBADO', "
            + "'NO_APROBADO')";

    private static final String COUNT_BY_STUDENT_AND_PERIOD_QUERY =
            "SELECT COUNT(*) FROM INSCRIPCION i INNER JOIN ASIGNACION_AREA aa ON "
            + "aa.id = i.asignacion_area_id INNER JOIN CURSO c ON c.id = "
            + "i.curso_id WHERE aa.estudiante_id = ? AND c.periodo_id = ? AND "
            + "i.estado IN ('EN_CURSO', 'APROBADO', 'NO_APROBADO')";

    private static final String COUNT_ATTEMPTS_QUERY =
            "SELECT COUNT(*) FROM INSCRIPCION i INNER JOIN ASIGNACION_AREA aa ON "
            + "aa.id = i.asignacion_area_id INNER JOIN CURSO c ON c.id = "
            + "i.curso_id WHERE aa.estudiante_id = ? AND "
            + "c.experiencia_educativa_id = ? AND i.estado IN ('EN_CURSO', "
            + "'APROBADO', 'NO_APROBADO')";

    private static final String COUNT_APPROVED_ATTEMPTS_QUERY =
            "SELECT COUNT(*) FROM INSCRIPCION i INNER JOIN ASIGNACION_AREA aa ON "
            + "aa.id = i.asignacion_area_id INNER JOIN CURSO c ON c.id = "
            + "i.curso_id WHERE aa.estudiante_id = ? AND "
            + "c.experiencia_educativa_id = ? AND i.estado = 'APROBADO'";

    private static final String UPDATE_STATUS_QUERY =
            "UPDATE INSCRIPCION SET estado = ? WHERE id = ?";

    private static final String UPDATE_GRADE_QUERY =
            "UPDATE INSCRIPCION SET calificacion = ?, comentario_calificacion = "
            + "?, calificado_por = ?, fecha_calificacion = CURRENT_TIMESTAMP, "
            + "estado = ? WHERE id = ?";

    private static final String CANCEL_ACTIVE_BY_AREA_ASSIGNMENT_QUERY =
            "UPDATE INSCRIPCION SET estado = ? WHERE asignacion_area_id = ? AND "
            + "estado = 'EN_CURSO'";

    private final Connection connection;

    public EnrollmentDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(Enrollment enrollment) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_ENROLLMENT_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, enrollment.getAreaAssignmentId());
            statement.setInt(2, enrollment.getCourseId());
            statement.setInt(3, enrollment.getAreaId());
            statement.setString(4, enrollment.getStatus().name());
            statement.setString(5, enrollment.getType().name());

            if (statement.executeUpdate() != 1) {
                throw new SQLException("No se registró la inscripción.");
            }

            return getGeneratedId(statement);
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al registrar la inscripción.", exception);
        }
    }

    @Override
    public Optional<Enrollment> findById(int id) throws DataAccessException {
        List<Enrollment> enrollments = findEnrollments(SELECT_ENROLLMENT_BY_ID_QUERY, id);

        return enrollments.stream().findFirst();
    }

    @Override
    public Optional<EnrollmentDetails> findDetailsById(int id) throws DataAccessException {
        List<EnrollmentDetails> details = findDetails(SELECT_DETAILS_BY_ID_QUERY, id);

        return details.stream().findFirst();
    }

    @Override
    public List<Enrollment> findByCourse(int courseId) throws DataAccessException {
        return findEnrollments(FIND_BY_COURSE_QUERY, courseId);
    }

    @Override
    public List<Enrollment> findByAreaAssignment(int areaAssignmentId)
            throws DataAccessException {
        return findEnrollments(FIND_BY_AREA_ASSIGNMENT_QUERY, areaAssignmentId);
    }

    @Override
    public List<Enrollment> findByStudent(int studentId) throws DataAccessException {
        return findEnrollments(FIND_BY_STUDENT_QUERY, studentId);
    }

    @Override
    public List<Enrollment> findActiveByStudent(int studentId) throws DataAccessException {
        return findEnrollments(FIND_ACTIVE_BY_STUDENT_QUERY, studentId);
    }

    @Override
    public List<EnrollmentDetails> findDetailsByCourse(int courseId)
            throws DataAccessException {
        return findDetails(FIND_DETAILS_BY_COURSE_QUERY, courseId);
    }

    @Override
    public List<EnrollmentDetails> findActiveDetailsByCourse(int courseId)
            throws DataAccessException {
        return findDetails(FIND_ACTIVE_DETAILS_BY_COURSE_QUERY, courseId);
    }

    @Override
    public int countActiveByCourse(int courseId) throws DataAccessException {
        return count(COUNT_ACTIVE_BY_COURSE_QUERY, courseId, null);
    }

    @Override
    public int countByStudentAndCourse(int studentId, int courseId)
            throws DataAccessException {
        return count(COUNT_BY_STUDENT_AND_COURSE_QUERY, studentId, courseId);
    }

    @Override
    public int countByStudentAndPeriod(int studentId, int periodId)
            throws DataAccessException {
        return count(COUNT_BY_STUDENT_AND_PERIOD_QUERY, studentId, periodId);
    }

    @Override
    public int countAttempts(int studentId, int educationalExperienceId)
            throws DataAccessException {
        return count(COUNT_ATTEMPTS_QUERY, studentId, educationalExperienceId);
    }

    @Override
    public int countApprovedAttempts(int studentId, int educationalExperienceId)
            throws DataAccessException {
        return count(COUNT_APPROVED_ATTEMPTS_QUERY, studentId, educationalExperienceId);
    }

    @Override
    public int updateStatus(int id, EnrollmentStatus status) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_STATUS_QUERY)) {
            statement.setString(1, status.name());
            statement.setInt(2, id);

            return toResult(statement.executeUpdate());
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al actualizar el estado de la inscripción.", exception);
        }
    }

    @Override
    public int updateGrade(Enrollment enrollment) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_GRADE_QUERY)) {
            statement.setBigDecimal(1, enrollment.getGrade());
            statement.setString(2, enrollment.getGradeComment());
            statement.setInt(3, enrollment.getGradedBy());
            statement.setString(4, enrollment.getStatus().name());
            statement.setInt(5, enrollment.getId());

            return toResult(statement.executeUpdate());
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al registrar la calificación.", exception);
        }
    }

    @Override
    public int cancelActiveByAreaAssignment(int areaAssignmentId, EnrollmentStatus status)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(CANCEL_ACTIVE_BY_AREA_ASSIGNMENT_QUERY)) {
            statement.setString(1, status.name());
            statement.setInt(2, areaAssignmentId);

            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al cancelar las inscripciones vigentes.", exception);
        }
    }

    private int toResult(int affectedRows) {
        if (affectedRows > 0) {
            return SUCCESS;
        }

        return FAILURE;
    }

    private int count(String query, int first, Integer second) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, first);

            if (second != null) {
                statement.setInt(2, second);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();

                return resultSet.getInt(1);
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al contar las inscripciones.", exception);
        }
    }

    private List<Enrollment> findEnrollments(String query, int parameter)
            throws DataAccessException {
        List<Enrollment> enrollments = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, parameter);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    enrollments.add(buildEnrollment(resultSet));
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar las inscripciones.", exception);
        }

        if (enrollments.isEmpty()) {
            return Collections.emptyList();
        }

        return enrollments;
    }

    private List<EnrollmentDetails> findDetails(String query, int parameter)
            throws DataAccessException {
        List<EnrollmentDetails> details = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, parameter);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    details.add(buildDetails(resultSet));
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar los estudiantes inscritos.", exception);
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

    private EnrollmentDetails buildDetails(ResultSet resultSet) throws SQLException {
        EnrollmentDetails details = new EnrollmentDetails();

        details.setEnrollment(buildEnrollment(resultSet));
        details.setStudentId(resultSet.getInt("estudiante_id"));
        details.setEnrollmentNumber(resultSet.getString("matricula"));
        details.setStudentName(resultSet.getString("nombre_estudiante"));

        return details;
    }

    private Enrollment buildEnrollment(ResultSet resultSet) throws SQLException {
        Enrollment enrollment = new Enrollment();

        enrollment.setId(resultSet.getInt("id"));
        enrollment.setAreaAssignmentId(resultSet.getInt("asignacion_area_id"));
        enrollment.setCourseId(resultSet.getInt("curso_id"));
        enrollment.setAreaId(resultSet.getInt("area_id"));
        enrollment.setStatus(EnrollmentStatus.valueOf(resultSet.getString("estado")));
        enrollment.setGrade(resultSet.getBigDecimal("calificacion"));
        enrollment.setGradeComment(resultSet.getString("comentario_calificacion"));
        readDates(resultSet, enrollment);

        int gradedBy = resultSet.getInt("calificado_por");

        if (!resultSet.wasNull()) {
            enrollment.setGradedBy(gradedBy);
        }

        return enrollment;
    }

    private void readDates(ResultSet resultSet, Enrollment enrollment)
            throws SQLException {
        Timestamp enrollmentDate = resultSet.getTimestamp("fecha_inscripcion");

        if (enrollmentDate != null) {
            enrollment.setEnrollmentDate(enrollmentDate.toLocalDateTime());
        }

        Timestamp gradeDate = resultSet.getTimestamp("fecha_calificacion");

        if (gradeDate != null) {
            enrollment.setGradeDate(gradeDate.toLocalDateTime());
        }
    }
}
