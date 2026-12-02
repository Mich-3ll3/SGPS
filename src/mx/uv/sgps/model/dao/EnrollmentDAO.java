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
import mx.uv.sgps.model.pojo.Enrollment;
import mx.uv.sgps.model.pojo.EnrollmentStatus;
import mx.uv.sgps.service.interfaces.IEnrollmentDAO;

/**
 *
 * @author brian
 */
public class EnrollmentDAO implements IEnrollmentDAO {

    private static final Logger LOGGER =
            Logger.getLogger(EnrollmentDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_ENROLLMENT_BASE_QUERY =
            "SELECT i.id, i.asignacion_area_id, i.curso_id, i.area_id, "
            + "i.fecha_inscripcion, i.estado, i.calificacion, "
            + "i.comentario_calificacion, i.calificado_por, i.fecha_calificacion "
            + "FROM INSCRIPCION i ";

    private static final String INSERT_ENROLLMENT_QUERY =
            "INSERT INTO INSCRIPCION (asignacion_area_id, curso_id, area_id, "
            + "estado) VALUES (?, ?, ?, ?)";

    private static final String SELECT_ENROLLMENT_BY_ID_QUERY =
            SELECT_ENROLLMENT_BASE_QUERY
            + "WHERE i.id = ?";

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

    private static final String COUNT_ACTIVE_BY_COURSE_QUERY =
            "SELECT COUNT(*) FROM INSCRIPCION WHERE curso_id = ? AND estado = "
            + "'EN_CURSO'";

    private static final String COUNT_ATTEMPTS_QUERY =
            "SELECT COUNT(*) FROM INSCRIPCION i INNER JOIN ASIGNACION_AREA aa ON "
            + "aa.id = i.asignacion_area_id INNER JOIN CURSO c ON c.id = "
            + "i.curso_id WHERE aa.estudiante_id = ? AND "
            + "c.experiencia_educativa_id = ? AND i.estado IN ('EN_CURSO', "
            + "'APROBADO', 'NO_APROBADO')";

    private static final String UPDATE_STATUS_QUERY =
            "UPDATE INSCRIPCION SET estado = ? WHERE id = ?";

    private static final String UPDATE_COURSE_QUERY =
            "UPDATE INSCRIPCION SET curso_id = ? WHERE id = ?";

    private static final String CANCEL_ACTIVE_BY_AREA_ASSIGNMENT_QUERY =
            "UPDATE INSCRIPCION SET estado = ? WHERE asignacion_area_id = ? AND "
            + "estado = 'EN_CURSO'";

    @Override
    public int create(Enrollment enrollment) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(enrollment, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar la inscripción.", exception);

            throw new DataAccessException(
                    "Error al registrar la inscripción.", exception);
        }
    }

    public int create(Enrollment enrollment, Connection connection) throws DataAccessException {
        int generatedId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_ENROLLMENT_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, enrollment.getAreaAssignmentId());
            statement.setInt(2, enrollment.getCourseId());
            statement.setInt(3, enrollment.getAreaId());
            statement.setString(4, enrollment.getStatus().name());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                generatedId = getGeneratedId(statement);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar la inscripción.", exception);

            throw new DataAccessException(
                    "Error al registrar la inscripción.", exception);
        }

        return generatedId;
    }

    @Override
    public Optional<Enrollment> findById(int id) throws DataAccessException {
        Optional<Enrollment> optionalEnrollment = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_ENROLLMENT_BY_ID_QUERY)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalEnrollment = buildOptionalEnrollment(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar la inscripción.", exception);

            throw new DataAccessException(
                    "Error al consultar la inscripción.", exception);
        }

        return optionalEnrollment;
    }

    @Override
    public List<Enrollment> findByCourse(int courseId) throws DataAccessException {
        List<Enrollment> enrollments = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_BY_COURSE_QUERY)) {
            statement.setInt(1, courseId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    enrollments.add(buildEnrollment(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las inscripciones del curso.", exception);

            throw new DataAccessException(
                    "Error al consultar las inscripciones del curso.", exception);
        }

        return enrollments;
    }

    @Override
    public List<Enrollment> findByAreaAssignment(int areaAssignmentId) throws DataAccessException {
        List<Enrollment> enrollments = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_BY_AREA_ASSIGNMENT_QUERY)) {
            statement.setInt(1, areaAssignmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    enrollments.add(buildEnrollment(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las inscripciones de la asignación.", exception);

            throw new DataAccessException(
                    "Error al consultar las inscripciones de la asignación.", exception);
        }

        return enrollments;
    }

    @Override
    public List<Enrollment> findByStudent(int studentId) throws DataAccessException {
        List<Enrollment> enrollments = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_BY_STUDENT_QUERY)) {
            statement.setInt(1, studentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    enrollments.add(buildEnrollment(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las inscripciones del estudiante.", exception);

            throw new DataAccessException(
                    "Error al consultar las inscripciones del estudiante.", exception);
        }

        return enrollments;
    }

    @Override
    public List<Enrollment> findActiveByStudent(int studentId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findActiveByStudent(studentId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al consultar las inscripciones en curso del "
                    + "estudiante.", exception);

            throw new DataAccessException(
                    "Error al consultar las inscripciones en curso del estudiante.", exception);
        }
    }

    public List<Enrollment> findActiveByStudent(int studentId, Connection connection)
            throws DataAccessException {
        List<Enrollment> enrollments = new ArrayList<>();

        try (PreparedStatement statement =
                connection.prepareStatement(FIND_ACTIVE_BY_STUDENT_QUERY)) {
            statement.setInt(1, studentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    enrollments.add(buildEnrollment(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las inscripciones en curso del estudiante.", exception);

            throw new DataAccessException(
                    "Error al consultar las inscripciones en curso del estudiante.", exception);
        }

        return enrollments;
    }

    @Override
    public int countActiveByCourse(int courseId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return countActiveByCourse(courseId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al contar las inscripciones en curso del curso.", exception);

            throw new DataAccessException(
                    "Error al contar las inscripciones en curso del curso.", exception);
        }
    }

    public int countActiveByCourse(int courseId, Connection connection) throws DataAccessException {
        int total = 0;

        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_ACTIVE_BY_COURSE_QUERY)) {
            statement.setInt(1, courseId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    total = resultSet.getInt(1);
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al contar las inscripciones en curso del curso.", exception);

            throw new DataAccessException(
                    "Error al contar las inscripciones en curso del curso.", exception);
        }

        return total;
    }

    @Override
    public int countAttempts(int studentId, int educationalExperienceId)
            throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return countAttempts(studentId, educationalExperienceId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al contar los intentos del estudiante en la "
                    + "experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al contar los intentos del estudiante en la experiencia "
                    + "educativa.", exception);
        }
    }

    public int countAttempts(int studentId, int educationalExperienceId, Connection connection)
            throws DataAccessException {
        int total = 0;

        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_ATTEMPTS_QUERY)) {
            statement.setInt(1, studentId);
            statement.setInt(2, educationalExperienceId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    total = resultSet.getInt(1);
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al contar los intentos del estudiante en la experiencia "
                    + "educativa.", exception);

            throw new DataAccessException(
                    "Error al contar los intentos del estudiante en la experiencia "
                    + "educativa.", exception);
        }

        return total;
    }

    @Override
    public int updateStatus(int id, EnrollmentStatus status) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return updateStatus(id, status, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar el estado de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al actualizar el estado de la inscripción.", exception);
        }
    }

    public int updateStatus(int id, EnrollmentStatus status, Connection connection)
            throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_STATUS_QUERY)) {
            statement.setString(1, status.name());
            statement.setInt(2, id);

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar el estado de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al actualizar el estado de la inscripción.", exception);
        }

        return result;
    }

    @Override
    public int updateCourse(int id, int courseId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return updateCourse(id, courseId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al cambiar el curso de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al cambiar el curso de la inscripción.", exception);
        }
    }

    public int updateCourse(int id, int courseId, Connection connection)
            throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_COURSE_QUERY)) {
            statement.setInt(1, courseId);
            statement.setInt(2, id);

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al cambiar el curso de la inscripción.", exception);

            throw new DataAccessException(
                    "Error al cambiar el curso de la inscripción.", exception);
        }

        return result;
    }

    @Override
    public int cancelActiveByAreaAssignment(int areaAssignmentId, EnrollmentStatus status)
            throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return cancelActiveByAreaAssignment(areaAssignmentId, status, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al cancelar las inscripciones en curso de la "
                    + "asignación.", exception);

            throw new DataAccessException(
                    "Error al cancelar las inscripciones en curso de la asignación.", exception);
        }
    }

    public int cancelActiveByAreaAssignment(
            int areaAssignmentId,
            EnrollmentStatus status,
            Connection connection)
            throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(CANCEL_ACTIVE_BY_AREA_ASSIGNMENT_QUERY)) {
            statement.setString(1, status.name());
            statement.setInt(2, areaAssignmentId);

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al cancelar las inscripciones en curso de la asignación.", exception);

            throw new DataAccessException(
                    "Error al cancelar las inscripciones en curso de la asignación.", exception);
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

    private Optional<Enrollment> buildOptionalEnrollment(ResultSet resultSet)
            throws SQLException {

        Optional<Enrollment> optionalEnrollment = Optional.empty();

        if (resultSet.next()) {
            optionalEnrollment = Optional.of(buildEnrollment(resultSet));
        }

        return optionalEnrollment;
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

        Timestamp enrollmentDate = resultSet.getTimestamp("fecha_inscripcion");

        if (enrollmentDate != null) {
            enrollment.setEnrollmentDate(enrollmentDate.toLocalDateTime());
        }

        int gradedBy = resultSet.getInt("calificado_por");

        if (!resultSet.wasNull()) {
            enrollment.setGradedBy(gradedBy);
        }

        Timestamp gradeDate = resultSet.getTimestamp("fecha_calificacion");

        if (gradeDate != null) {
            enrollment.setGradeDate(gradeDate.toLocalDateTime());
        }

        return enrollment;
    }
}