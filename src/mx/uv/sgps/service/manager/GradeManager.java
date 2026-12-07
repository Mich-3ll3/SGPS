package mx.uv.sgps.service.manager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import mx.uv.sgps.model.dao.AttendanceDAO;
import mx.uv.sgps.model.dao.EnrollmentDAO;
import mx.uv.sgps.model.dao.GuardDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AttendanceStatus;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.Enrollment;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.EnrollmentStatus;
import mx.uv.sgps.model.pojo.GradeResult;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.validation.GradeValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IEnrollmentDAO;
import mx.uv.sgps.service.interfaces.IGuardDAO;
import mx.uv.sgps.service.manager.OperationContextManager.AuditEntry;
import mx.uv.sgps.service.manager.OperationContextManager.NoticeEntry;

/**
 *
 * @author brian
 */
public class GradeManager {

    private static final String ENTITY = "INSCRIPCION";
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR = "No tienes permiso para calificar.";
    private static final String INVALID_GRADE_ERROR =
            "La calificación debe ser un número entre 0 y 10 con máximo dos decimales";

    public List<CourseDetails> findCourses() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireGrader(transaction);
            List<CourseDetails> courses =
                    OperationContextManager.findManagedCourses(transaction, actor);

            transaction.commit();

            return courses;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<EnrollmentDetails> findStudents(int courseId)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireGrader(transaction);

            OperationContextManager.requireManagedCourse(transaction, actor, courseId);

            List<EnrollmentDetails> students =
                    new EnrollmentDAO(transaction).findDetailsByCourse(courseId);

            transaction.commit();

            return students;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public GradeResult saveGrade(int enrollmentId, String gradeText)
            throws BusinessException, ServiceException {
        if (!GradeValidation.isValidGrade(gradeText)) {
            throw new BusinessException(INVALID_GRADE_ERROR);
        }

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireGrader(transaction);
            IEnrollmentDAO enrollmentDAO = new EnrollmentDAO(transaction);
            EnrollmentDetails details = enrollmentDAO.findDetailsById(enrollmentId)
                    .orElseThrow(() -> new BusinessException(
                            "La inscripción seleccionada no existe."));

            OperationContextManager.requireManagedCourse(transaction, actor,
                    details.getEnrollment().getCourseId());
            verifyGradable(details.getEnrollment());

            GradeResult result = evaluate(transaction, details.getEnrollment(),
                    GradeValidation.parseGrade(gradeText));

            details.getEnrollment().setStatus(result.getStatus());
            persist(transaction, actor, details);
            transaction.commit();

            return result;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private User requireGrader(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        return OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                UserRole.TUTOR, UserRole.COORDINADOR);
    }

    private void verifyGradable(Enrollment enrollment) throws BusinessException {
        if (enrollment.getStatus() == EnrollmentStatus.CANCELADA
                || enrollment.getStatus() == EnrollmentStatus.CANCELADA_CAMBIO_AREA) {
            throw new BusinessException("No es posible calificar una inscripción cancelada.");
        }
    }

    private GradeResult evaluate(DatabaseTransaction transaction, Enrollment enrollment,
            BigDecimal grade) throws DataAccessException {
        IGuardDAO guardDAO = new GuardDAO(transaction);
        GradeResult result = new GradeResult();
        int required = guardDAO.findByEnrollment(enrollment.getId()).size();
        int attended = new AttendanceDAO(transaction).countByEnrollmentAndStatus(
                enrollment.getId(), AttendanceStatus.ASISTIO);
        int pending = guardDAO.countDueWithoutAttendance(enrollment.getId(),
                LocalDateTime.now());

        result.setAttendancePercentage(GradeValidation.calculatePercentage(attended, required));
        enrollment.setGrade(grade);

        if (pending > 0) {
            result.setStatus(EnrollmentStatus.EN_CURSO);
            result.setDefinitive(false);

            return result;
        }

        result.setDefinitive(true);
        result.setStatus(EnrollmentStatus.NO_APROBADO);

        if (GradeValidation.isPassingGrade(grade)
                && GradeValidation.hasSufficientAttendance(attended, required)) {
            result.setStatus(EnrollmentStatus.APROBADO);
        }

        return result;
    }

    private void persist(DatabaseTransaction transaction, User actor,
            EnrollmentDetails details) throws DataAccessException {
        Enrollment enrollment = details.getEnrollment();

        enrollment.setGradedBy(actor.getId());
        enrollment.setGradeDate(LocalDateTime.now());

        if (new EnrollmentDAO(transaction).updateGrade(enrollment) <= 0) {
            throw new DataAccessException("No se pudo guardar la calificación.", null);
        }

        OperationContextManager.recordAudit(transaction, actor,
                new AuditEntry("CALIFICAR", ENTITY).record(enrollment.getId(),
                "Calificación registrada: " + enrollment.getGrade() + "."));
        OperationContextManager.recordNotice(transaction,
                new NoticeEntry(details.getStudentId(), "Calificación registrada", ENTITY)
                .reference(enrollment.getId(),
                "Se registró tu calificación: " + enrollment.getGrade() + "."));
    }
}
