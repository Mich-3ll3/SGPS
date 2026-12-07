package mx.uv.sgps.model.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Objects;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Certificate;
import mx.uv.sgps.model.pojo.CertificateStatus;
import mx.uv.sgps.model.pojo.CertificateReviewDetails;
import mx.uv.sgps.service.interfaces.ICertificateDAO;

/**
 *
 * @author m1ch3
 */

public class CertificateDAO implements ICertificateDAO {

    private final Connection connection;

    public CertificateDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    private static final String SELECT_ENROLLMENT_STATUS_QUERY =
            "SELECT estado FROM INSCRIPCION WHERE id = ? FOR UPDATE";

    private static final String SELECT_ACCREDITED_HOURS_QUERY =
            "SELECT COALESCE(ROUND(SUM(TIME_TO_SEC(TIMEDIFF(g.hora_fin, "
            + "g.hora_inicio))) / 3600.0, 2), 0.00) AS accredited_hours "
            + "FROM ASIGNACION_AREA aa INNER JOIN INSCRIPCION i "
            + "ON i.asignacion_area_id = aa.id INNER JOIN GUARDIA g "
            + "ON g.inscripcion_id = i.id INNER JOIN ASISTENCIA ast "
            + "ON ast.guardia_id = g.id WHERE aa.estudiante_id = ? "
            + "AND aa.fecha_fin IS NULL AND i.estado = 'APROBADO' "
            + "AND ast.estado = 'ASISTIO' "
            + "AND TIMESTAMP(g.fecha, g.hora_fin) <= CURRENT_TIMESTAMP "
            + "AND EXISTS (SELECT 1 FROM CONSTANCIA c "
            + "WHERE c.inscripcion_id = i.id AND c.estado = 'APROBADA')";

    private static final String SELECT_ACADEMIC_PROGRESS_QUERY =
        "SELECT g.inscripcion_id, "
        + "COUNT(*) AS required_guards, "
        + "COUNT(ast.guardia_id) AS recorded_guards, "
        + "SUM(CASE WHEN ast.estado = 'ASISTIO' "
        + "THEN 1 ELSE 0 END) AS attended_guards, "
        + "SUM(CASE WHEN ast.estado = 'ASISTIO' "
        + "THEN TIME_TO_SEC(TIMEDIFF(g.hora_fin, g.hora_inicio)) "
        + "ELSE 0 END) AS attended_seconds "
        + "FROM GUARDIA g "
        + "LEFT JOIN ASISTENCIA ast ON g.id = ast.guardia_id "
        + "WHERE TIMESTAMP(g.fecha, g.hora_fin) <= CURRENT_TIMESTAMP "
        + "GROUP BY g.inscripcion_id";
    
    private static final String SELECT_CERTIFICATE_QUERY =
            "SELECT c.id, c.inscripcion_id, c.ruta_archivo, "
            + "c.fecha_subida, c.comentario_estudiante, c.estado, "
            + "c.comentario_revision, c.revisor_id, c.fecha_revision "
            + "FROM CONSTANCIA c ";

    private static final String SELECT_PENDING_CERTIFICATES_QUERY =
            SELECT_CERTIFICATE_QUERY
            + "WHERE c.estado = 'EN_REVISION' "
            + "ORDER BY c.fecha_subida ASC, c.id ASC";

    private static final String SELECT_CERTIFICATE_BY_ID_QUERY =
            SELECT_CERTIFICATE_QUERY
            + "WHERE c.id = ?";
    
    private static final String SELECT_REVIEW_DETAILS_QUERY =
        "SELECT c.id, c.inscripcion_id, c.ruta_archivo, "
        + "c.fecha_subida, c.comentario_estudiante, c.estado, "
        + "c.comentario_revision, c.revisor_id, c.fecha_revision, "
        + "e.usuario_id AS student_id, "
        + "e.matricula, "
        + "CONCAT_WS(' ', u.nombre, u.apellido_paterno, "
        + "u.apellido_materno) AS student_name, "
        + "ee.nombre AS course_name, "
        + "cu.nrc, "
        + "a.nombre AS area_name, "
        + "i.estado AS enrollment_status, "
        + "i.calificacion, "
        + "CASE WHEN ap.required_guards > 0 "
        + "AND ap.required_guards = ap.recorded_guards "
        + "THEN ROUND(ap.attended_guards * 100.0 "
        + "/ ap.required_guards, 2) "
        + "ELSE NULL END AS attendance_percentage, "
        + "COALESCE(ROUND(ap.attended_seconds / 3600.0, 2), "
        + "0.00) AS fulfilled_hours "
        + "FROM CONSTANCIA c "
        + "INNER JOIN INSCRIPCION i ON c.inscripcion_id = i.id "
        + "INNER JOIN ASIGNACION_AREA aa "
        + "ON i.asignacion_area_id = aa.id "
        + "INNER JOIN ESTUDIANTE e "
        + "ON aa.estudiante_id = e.usuario_id "
        + "INNER JOIN USUARIO u ON e.usuario_id = u.id "
        + "INNER JOIN CURSO cu ON i.curso_id = cu.id "
        + "INNER JOIN EXPERIENCIA_EDUCATIVA ee "
        + "ON cu.experiencia_educativa_id = ee.id "
        + "INNER JOIN AREA a ON cu.area_id = a.id "
        + "LEFT JOIN (" + SELECT_ACADEMIC_PROGRESS_QUERY + ") ap "
        + "ON i.id = ap.inscripcion_id ";
    
    private static final String SELECT_PENDING_REVIEW_DETAILS_QUERY =
        SELECT_REVIEW_DETAILS_QUERY
        + "WHERE c.estado = 'EN_REVISION' "
        + "ORDER BY c.fecha_subida ASC, c.id ASC";

    private static final String SEARCH_PENDING_REVIEW_DETAILS_QUERY =
            SELECT_REVIEW_DETAILS_QUERY
            + "WHERE c.estado = 'EN_REVISION' "
            + "AND (e.matricula LIKE ? "
            + "OR CONCAT_WS(' ', u.nombre, u.apellido_paterno, "
            + "u.apellido_materno) LIKE ? "
            + "OR ee.nombre LIKE ? "
            + "OR cu.nrc LIKE ? "
            + "OR a.nombre LIKE ?) "
            + "ORDER BY c.fecha_subida ASC, c.id ASC";

    private static final String SELECT_REVIEW_DETAILS_BY_ID_QUERY =
            SELECT_REVIEW_DETAILS_QUERY
            + "WHERE c.id = ?";

    private static final String SEARCH_PENDING_CERTIFICATES_QUERY =
            SELECT_CERTIFICATE_QUERY
            + "INNER JOIN INSCRIPCION i ON c.inscripcion_id = i.id "
            + "INNER JOIN ASIGNACION_AREA aa "
            + "ON i.asignacion_area_id = aa.id "
            + "INNER JOIN ESTUDIANTE e ON aa.estudiante_id = e.usuario_id "
            + "INNER JOIN USUARIO u ON e.usuario_id = u.id "
            + "INNER JOIN CURSO cu ON i.curso_id = cu.id "
            + "INNER JOIN EXPERIENCIA_EDUCATIVA ee "
            + "ON cu.experiencia_educativa_id = ee.id "
            + "INNER JOIN AREA a ON cu.area_id = a.id "
            + "WHERE c.estado = 'EN_REVISION' "
            + "AND (e.matricula LIKE ? "
            + "OR CONCAT_WS(' ', u.nombre, u.apellido_paterno, "
            + "u.apellido_materno) LIKE ? "
            + "OR ee.nombre LIKE ? "
            + "OR cu.nrc LIKE ? "
            + "OR a.nombre LIKE ?) "
            + "ORDER BY c.fecha_subida ASC, c.id ASC";

    private static final String VALIDATE_CERTIFICATE_QUERY =
            "UPDATE CONSTANCIA c "
            + "INNER JOIN INSCRIPCION i ON c.inscripcion_id = i.id "
            + "SET c.estado = ?, "
            + "c.comentario_revision = ?, "
            + "c.revisor_id = ?, "
            + "c.fecha_revision = CURRENT_TIMESTAMP "
            + "WHERE c.id = ? "
            + "AND c.estado = 'EN_REVISION' "
            + "AND (? = 'RECHAZADA' "
            + "OR (? = 'APROBADA' AND i.estado = 'APROBADO'))";

    @Override
    public List<Certificate> findAllPending() throws DataAccessException {

        List<Certificate> certificateList = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(
                        SELECT_PENDING_CERTIFICATES_QUERY);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                certificateList.add(buildCertificate(resultSet));
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar las constancias en revisión.",
                    exception);
        }

        if (certificateList.isEmpty()) {
            return Collections.emptyList();
        }
        return certificateList;
    }

    @Override
    public List<Certificate> searchPending(String searchTerm) throws DataAccessException {

        List<Certificate> certificateList = new ArrayList<>();
        String searchPattern = "%" + searchTerm + "%";

        try (PreparedStatement statement = connection.prepareStatement(
                        SEARCH_PENDING_CERTIFICATES_QUERY)) {

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);
            statement.setString(3, searchPattern);
            statement.setString(4, searchPattern);
            statement.setString(5, searchPattern);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    certificateList.add(buildCertificate(resultSet));
                }
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al buscar constancias en revisión.",
                    exception);
        }

        if (certificateList.isEmpty()) {
            return Collections.emptyList();
        }
        return certificateList;
    }

    @Override
    public Optional<Certificate> findById(int id) throws DataAccessException {

        Optional<Certificate> optionalCertificate = Optional.empty();

        try (PreparedStatement statement = connection.prepareStatement(
                        SELECT_CERTIFICATE_BY_ID_QUERY)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalCertificate = buildOptionalCertificate(resultSet);
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar la constancia seleccionada.",
                    exception);
        }

        return optionalCertificate;
    }
    
    @Override
    public List<CertificateReviewDetails> findAllPendingReviewDetails()
            throws DataAccessException {

        List<CertificateReviewDetails> reviewDetailsList =
                new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(
                        SELECT_PENDING_REVIEW_DETAILS_QUERY);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                reviewDetailsList.add(buildReviewDetails(resultSet));
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar los detalles de las constancias.",
                    exception);
        }

        if (reviewDetailsList.isEmpty()) {
            return Collections.emptyList();
        }
        return reviewDetailsList;
    }
    
    @Override
    public Optional<CertificateReviewDetails> findReviewDetailsById(
            int id) throws DataAccessException {

        Optional<CertificateReviewDetails> optionalReviewDetails =
                Optional.empty();

        try (PreparedStatement statement = connection.prepareStatement(
                        SELECT_REVIEW_DETAILS_BY_ID_QUERY)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalReviewDetails =
                        buildOptionalReviewDetails(resultSet);
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar la información académica.",
                    exception);
        }

        return optionalReviewDetails;
    }
    
    @Override
    public List<CertificateReviewDetails> searchPendingReviewDetails(String searchTerm) 
            throws DataAccessException {

        List<CertificateReviewDetails> reviewDetailsList =
                new ArrayList<>();

        String searchPattern = "%" + searchTerm + "%";

        try (PreparedStatement statement = connection.prepareStatement(
                        SEARCH_PENDING_REVIEW_DETAILS_QUERY)) {

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);
            statement.setString(3, searchPattern);
            statement.setString(4, searchPattern);
            statement.setString(5, searchPattern);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    reviewDetailsList.add(buildReviewDetails(resultSet));
                }
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al buscar los detalles de las constancias.",
                    exception);
        }

        if (reviewDetailsList.isEmpty()) {
            return Collections.emptyList();
        }
        return reviewDetailsList;
    }

    @Override
    public int validate(Certificate certificate) throws DataAccessException {
        String status = certificate.getStatus().name();
        try (PreparedStatement statement = connection.prepareStatement(
                VALIDATE_CERTIFICATE_QUERY)) {
            statement.setString(1, status);
            statement.setString(2, certificate.getReviewComment());
            statement.setInt(3, certificate.getReviewerId());
            statement.setInt(4, certificate.getId());
            statement.setString(5, status);
            statement.setString(6, status);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DataAccessException("Error al guardar el dictamen.", exception);
        }
    }

    @Override
    public Optional<Certificate> findByIdForUpdate(int id) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_CERTIFICATE_BY_ID_QUERY + " FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return buildOptionalCertificate(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al bloquear la constancia.", exception);
        }
    }

    @Override
    public boolean isEnrollmentApproved(int enrollmentId) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_ENROLLMENT_STATUS_QUERY)) {
            statement.setInt(1, enrollmentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && "APROBADO".equals(resultSet.getString("estado"));
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al verificar la aprobación del curso.", exception);
        }
    }

    @Override
    public BigDecimal sumAccreditedHours(int studentId) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_ACCREDITED_HOURS_QUERY)) {
            statement.setInt(1, studentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getBigDecimal("accredited_hours");
                }
                throw new SQLException("No se obtuvo el total de horas.");
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar las horas acreditadas.", exception);
        }
    }

    private Optional<Certificate> buildOptionalCertificate(ResultSet resultSet) 
            throws SQLException {

        Optional<Certificate> optionalCertificate = Optional.empty();

        if (resultSet.next()) {
            optionalCertificate = Optional.of(
                    buildCertificate(resultSet));
        }

        return optionalCertificate;
    }

    private Certificate buildCertificate(ResultSet resultSet) throws SQLException {

        Certificate certificate = new Certificate();

        certificate.setId(resultSet.getInt("id"));
        certificate.setEnrollmentId(
                resultSet.getInt("inscripcion_id"));
        certificate.setFilePath(
                resultSet.getString("ruta_archivo"));
        certificate.setStudentComment(
                resultSet.getString("comentario_estudiante"));
        certificate.setStatus(
                CertificateStatus.valueOf(
                        resultSet.getString("estado")));
        certificate.setReviewComment(
                resultSet.getString("comentario_revision"));

        int reviewerId = resultSet.getInt("revisor_id");

        if (!resultSet.wasNull()) {
            certificate.setReviewerId(reviewerId);
        }

        Timestamp uploadDate = resultSet.getTimestamp("fecha_subida");
        Timestamp reviewDate = resultSet.getTimestamp("fecha_revision");

        if (uploadDate != null) {
            certificate.setUploadDate(uploadDate.toLocalDateTime());
        }

        if (reviewDate != null) {
            certificate.setReviewDate(reviewDate.toLocalDateTime());
        }

        return certificate;
    }
    
    private Optional<CertificateReviewDetails> buildOptionalReviewDetails(ResultSet resultSet) 
            throws SQLException {

        Optional<CertificateReviewDetails> optionalReviewDetails =
                Optional.empty();

        if (resultSet.next()) {
            optionalReviewDetails = Optional.of(
                    buildReviewDetails(resultSet));
        }

        return optionalReviewDetails;
    }
    
    private CertificateReviewDetails buildReviewDetails(ResultSet resultSet) throws SQLException {

        CertificateReviewDetails reviewDetails =
                new CertificateReviewDetails();

        reviewDetails.setCertificate(buildCertificate(resultSet));

        reviewDetails.setStudentId(
                resultSet.getInt("student_id"));

        reviewDetails.setEnrollmentNumber(
                resultSet.getString("matricula"));

        reviewDetails.setStudentName(
                resultSet.getString("student_name"));

        reviewDetails.setCourseName(
                resultSet.getString("course_name"));

        reviewDetails.setNrc(
                resultSet.getString("nrc"));

        reviewDetails.setAreaName(
                resultSet.getString("area_name"));

        reviewDetails.setEnrollmentStatus(
                resultSet.getString("enrollment_status"));

        reviewDetails.setGrade(
                resultSet.getBigDecimal("calificacion"));

        reviewDetails.setAttendancePercentage(
                resultSet.getBigDecimal("attendance_percentage"));

        reviewDetails.setFulfilledHours(
                resultSet.getBigDecimal("fulfilled_hours"));

        return reviewDetails;
    }
}