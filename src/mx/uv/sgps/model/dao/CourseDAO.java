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
import java.util.Collections;
import java.util.Objects;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.service.interfaces.ICourseDAO;

public class CourseDAO implements ICourseDAO {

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

    private static final String LOCK_SUBJECT_QUERY =
            "SELECT id FROM EXPERIENCIA_EDUCATIVA WHERE id = ? AND estado = 'ACTIVA' FOR UPDATE";

    private static final String UPDATE_QUERY =
            "UPDATE CURSO SET cupo = ?, fecha_inicio = ?, fecha_fin = ?, "
            + "area_id = ?, tutor_id = ? WHERE id = ?";

    private static final String UPDATE_STATUS_QUERY =
            "UPDATE CURSO SET estado = ? WHERE id = ?";

    private static final String LOCK_BY_ID_QUERY = SELECT_BY_ID_QUERY + " FOR UPDATE";

    private static final String SELECT_ENROLLED_BY_STUDENT_QUERY =
            "SELECT c.id, c.nrc, c.seccion, c.experiencia_educativa_id, "
            + "c.periodo_id, c.area_id, c.tutor_id, c.fecha_inicio, c.fecha_fin, "
            + "c.cupo, c.estado FROM CURSO c INNER JOIN INSCRIPCION i ON "
            + "i.curso_id = c.id INNER JOIN ASIGNACION_AREA aa ON aa.id = "
            + "i.asignacion_area_id WHERE aa.estudiante_id = ? AND i.estado = "
            + "'EN_CURSO' AND c.estado = 'ACTIVO' ORDER BY c.id";

    private final Connection connection;

    public CourseDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(Course course)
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
            if (affectedRows == 1) {
                return getGeneratedId(statement);
            }
            throw new DataAccessException("No se obtuvo el identificador del registro.", null);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al registrar curso.", exception);
        }
    }

    @Override
    public Optional<Course> findById(int id)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_ID_QUERY)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readOptional(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar curso.", exception);
        }
    }

    @Override
    public List<Course> findAll()
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ALL_QUERY)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar registros.", exception);
        }
    }

    @Override
    public int existsByNrcAndPeriod(String nrc, int periodId)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(EXISTS_NRC_PERIOD_QUERY + " FOR UPDATE")) {
            statement.setString(1, nrc);
            statement.setInt(2, periodId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readExists(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al verificar clave del curso.", exception);
        }
    }

    @Override
    public List<Course> findByTutorAndDates(int tutorId, LocalDate startDate, LocalDate endDate)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_TUTOR_DATES_QUERY + " FOR UPDATE")) {
            statement.setInt(1, tutorId);
            statement.setDate(2, Date.valueOf(startDate));
            statement.setDate(3, Date.valueOf(endDate));
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar cursos del tutor.", exception);
        }
    }

    @Override
    public int lockActiveDependencies(Course course)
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
            throw new DataAccessException("Error al verificar datos activos.", exception);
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
        if (values.isEmpty()) {
            return Collections.emptyList();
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

    @Override
    public boolean lockActiveSubject(int id) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_SUBJECT_QUERY)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al verificar la materia.", exception);
        }
    }

    @Override
    public int update(Course course) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(UPDATE_QUERY)) {
            statement.setInt(1, course.getCapacity());
            statement.setDate(2, Date.valueOf(course.getStartDate()));
            statement.setDate(3, Date.valueOf(course.getEndDate()));
            statement.setInt(4, course.getAreaId());
            statement.setInt(5, course.getTutorId());
            statement.setInt(6, course.getId());
            if (statement.executeUpdate() > 0) {
                return SUCCESS;
            }
            return FAILURE;
        } catch (SQLException exception) {
            throw new DataAccessException("Error al actualizar el curso.", exception);
        }
    }

    @Override
    public int updateStatus(int id, RecordStatus status) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_STATUS_QUERY)) {
            statement.setString(1, status.name());
            statement.setInt(2, id);
            if (statement.executeUpdate() > 0) {
                return SUCCESS;
            }
            return FAILURE;
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al actualizar el estado del curso.", exception);
        }
    }

    @Override
    public Optional<Course> lockById(int id) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_BY_ID_QUERY)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readOptional(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar curso.", exception);
        }
    }

    @Override
    public List<Course> findEnrolledByStudent(int studentId) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ENROLLED_BY_STUDENT_QUERY)) {
            statement.setInt(1, studentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar los cursos del estudiante.", exception);
        }
    }

    public static boolean isDuplicateKey(DataAccessException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof SQLException) {
            return ((SQLException) cause).getErrorCode() == 1062;
        }
        return false;
    }
}
