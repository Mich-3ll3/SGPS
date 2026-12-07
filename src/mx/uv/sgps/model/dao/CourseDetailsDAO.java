package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.service.interfaces.ICourseDetailsDAO;

/**
 *
 * @author brian
 */
public class CourseDetailsDAO implements ICourseDetailsDAO {

    private static final String SELECT_DETAILS_BASE_QUERY =
            "SELECT c.id, c.nrc, c.seccion, c.experiencia_educativa_id, "
            + "c.periodo_id, c.area_id, c.tutor_id, c.fecha_inicio, c.fecha_fin, "
            + "c.cupo, c.estado, ee.clave AS materia_clave, ee.nombre AS "
            + "materia_nombre, a.nombre AS area_nombre, CONCAT_WS(' ', "
            + "ut.nombre, ut.apellido_paterno, ut.apellido_materno) AS "
            + "tutor_nombre, p.clave AS periodo_clave, (SELECT COUNT(*) FROM "
            + "INSCRIPCION i WHERE i.curso_id = c.id AND i.estado = 'EN_CURSO') "
            + "AS inscritos FROM CURSO c INNER JOIN EXPERIENCIA_EDUCATIVA ee ON "
            + "ee.id = c.experiencia_educativa_id INNER JOIN AREA a ON a.id = "
            + "c.area_id INNER JOIN USUARIO ut ON ut.id = c.tutor_id INNER JOIN "
            + "PERIODO_ESCOLAR p ON p.id = c.periodo_id ";

    private static final String ORDER_BY_CODE = "ORDER BY c.nrc, c.id";

    private static final String SELECT_BY_ID_QUERY =
            SELECT_DETAILS_BASE_QUERY + "WHERE c.id = ?";

    private static final String SEARCH_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE (c.nrc LIKE ? OR ee.nombre LIKE ? OR CONCAT_WS(' ', "
            + "ut.nombre, ut.apellido_paterno, ut.apellido_materno) LIKE ?) "
            + "AND (? = '' OR c.estado = ?) AND (? = 0 OR c.area_id = ?) "
            + ORDER_BY_CODE;

    private static final String SELECT_ACTIVE_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE c.estado = 'ACTIVO' AND a.estado = 'ACTIVO' " + ORDER_BY_CODE;

    private static final String SELECT_ACTIVE_BY_AREA_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE c.estado = 'ACTIVO' AND a.estado = 'ACTIVO' AND c.area_id = ? "
            + ORDER_BY_CODE;

    private static final String SELECT_ACTIVE_BY_TUTOR_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE c.estado = 'ACTIVO' AND a.estado = 'ACTIVO' AND c.tutor_id = ? "
            + ORDER_BY_CODE;

    private static final String SELECT_ACTIVE_BY_INACTIVE_TUTORS_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE c.estado = 'ACTIVO' AND a.estado = 'ACTIVO' AND ut.estado = "
            + "'INACTIVO' " + ORDER_BY_CODE;

    private static final String SELECT_ACTIVE_BY_STUDENT_QUERY =
            SELECT_DETAILS_BASE_QUERY
            + "WHERE c.estado = 'ACTIVO' AND a.estado = 'ACTIVO' AND c.id IN "
            + "(SELECT i.curso_id FROM INSCRIPCION i INNER JOIN ASIGNACION_AREA "
            + "aa ON aa.id = i.asignacion_area_id WHERE aa.estudiante_id = ? AND "
            + "i.estado = 'EN_CURSO') " + ORDER_BY_CODE;

    private final Connection connection;

    public CourseDetailsDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public Optional<CourseDetails> findById(int id) throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_ID_QUERY)) {
            statement.setInt(1, id);

            List<CourseDetails> details = readDetails(statement);

            return details.stream().findFirst();
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar el curso.", exception);
        }
    }

    @Override
    public List<CourseDetails> search(String criterion, Optional<RecordStatus> status,
            int areaId)
            throws DataAccessException {
        String pattern = "%" + criterion + "%";
        String statusName = "";

        if (status.isPresent()) {
            statusName = status.get().name();
        }

        try (PreparedStatement statement = connection.prepareStatement(SEARCH_QUERY)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, statusName);
            statement.setString(5, statusName);
            statement.setInt(6, areaId);
            statement.setInt(7, areaId);

            return readDetails(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al buscar cursos.", exception);
        }
    }

    @Override
    public List<CourseDetails> findActive() throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ACTIVE_QUERY)) {
            return readDetails(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar cursos.", exception);
        }
    }

    @Override
    public List<CourseDetails> findActiveByArea(int areaId) throws DataAccessException {
        return findWithParameter(SELECT_ACTIVE_BY_AREA_QUERY, areaId);
    }

    @Override
    public List<CourseDetails> findActiveByTutor(int tutorId) throws DataAccessException {
        return findWithParameter(SELECT_ACTIVE_BY_TUTOR_QUERY, tutorId);
    }

    @Override
    public List<CourseDetails> findActiveByInactiveTutors() throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_ACTIVE_BY_INACTIVE_TUTORS_QUERY)) {
            return readDetails(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar cursos.", exception);
        }
    }

    @Override
    public List<CourseDetails> findActiveByStudent(int studentId)
            throws DataAccessException {
        return findWithParameter(SELECT_ACTIVE_BY_STUDENT_QUERY, studentId);
    }

    private List<CourseDetails> findWithParameter(String query, int parameter)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, parameter);

            return readDetails(statement);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar cursos.", exception);
        }
    }

    private List<CourseDetails> readDetails(PreparedStatement statement)
            throws SQLException {
        List<CourseDetails> details = new ArrayList<>();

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

    private CourseDetails buildDetails(ResultSet resultSet) throws SQLException {
        CourseDetails details = new CourseDetails();

        details.setCourse(buildCourse(resultSet));
        details.setSubjectCode(resultSet.getString("materia_clave"));
        details.setSubjectName(resultSet.getString("materia_nombre"));
        details.setAreaName(resultSet.getString("area_nombre"));
        details.setTutorName(resultSet.getString("tutor_nombre"));
        details.setPeriodCode(resultSet.getString("periodo_clave"));
        details.setEnrolledCount(resultSet.getInt("inscritos"));

        return details;
    }

    private Course buildCourse(ResultSet resultSet) throws SQLException {
        Course course = new Course();
        Date startDate = resultSet.getDate("fecha_inicio");
        Date endDate = resultSet.getDate("fecha_fin");

        course.setId(resultSet.getInt("id"));
        course.setNrc(resultSet.getString("nrc"));
        course.setSection(resultSet.getString("seccion"));
        course.setSubjectId(resultSet.getInt("experiencia_educativa_id"));
        course.setPeriodId(resultSet.getInt("periodo_id"));
        course.setAreaId(resultSet.getInt("area_id"));
        course.setTutorId(resultSet.getInt("tutor_id"));
        course.setStartDate(startDate.toLocalDate());
        course.setEndDate(endDate.toLocalDate());
        course.setCapacity(resultSet.getInt("cupo"));
        course.setStatus(RecordStatus.valueOf(resultSet.getString("estado")));

        return course;
    }
}
