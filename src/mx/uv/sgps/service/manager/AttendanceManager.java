package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import mx.uv.sgps.model.dao.AttendanceDAO;
import mx.uv.sgps.model.dao.GuardDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Attendance;
import mx.uv.sgps.model.pojo.AttendanceStatus;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.GuardDetails;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAttendanceDAO;
import mx.uv.sgps.service.interfaces.IGuardDAO;
import mx.uv.sgps.service.manager.OperationContextManager.AuditEntry;
import mx.uv.sgps.service.manager.OperationContextManager.NoticeEntry;

/**
 *
 * @author brian
 */
public class AttendanceManager {

    private static final String ENTITY = "ASISTENCIA";
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR =
            "No tienes permiso para registrar asistencias.";

    public List<CourseDetails> findCourses() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireRegistrar(transaction);
            List<CourseDetails> courses =
                    OperationContextManager.findManagedCourses(transaction, actor);

            transaction.commit();

            return courses;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<GuardDetails> findGuards(int courseId, LocalDate date)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireRegistrar(transaction);

            OperationContextManager.requireManagedCourse(transaction, actor, courseId);

            List<GuardDetails> guards =
                    new GuardDAO(transaction).findDetailsByCourseAndDate(courseId, date);

            transaction.commit();

            return guards;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void registerAttendance(int courseId, LocalDate date,
            Map<Integer, AttendanceStatus> statuses)
            throws BusinessException, ServiceException {
        if (statuses == null || statuses.isEmpty()) {
            throw new BusinessException("No hay guardias para registrar asistencia.");
        }

        if (date.isAfter(LocalDate.now())) {
            throw new BusinessException(
                    "No es posible registrar asistencia en una fecha futura.");
        }

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireRegistrar(transaction);

            OperationContextManager.requireManagedCourse(transaction, actor, courseId);

            AttendanceBatch batch = new AttendanceBatch(transaction, actor, courseId);

            for (Map.Entry<Integer, AttendanceStatus> entry : statuses.entrySet()) {
                batch.register(entry);
            }

            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private User requireRegistrar(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        return OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                UserRole.TUTOR, UserRole.COORDINADOR);
    }

    private static final class AttendanceBatch {

        private final DatabaseTransaction transaction;
        private final User actor;
        private final int courseId;

        private AttendanceBatch(DatabaseTransaction transaction, User actor, int courseId) {
            this.transaction = transaction;
            this.actor = actor;
            this.courseId = courseId;
        }

        private void register(Map.Entry<Integer, AttendanceStatus> entry)
                throws BusinessException, DataAccessException {
            IGuardDAO guardDAO = new GuardDAO(transaction);
            IAttendanceDAO attendanceDAO = new AttendanceDAO(transaction);
            GuardDetails details = guardDAO.findDetailsById(entry.getKey())
                    .orElseThrow(() -> new BusinessException(
                            "La guardia seleccionada no existe."));

            if (details.getGuard().getCourseId() != courseId) {
                throw new BusinessException("La guardia no pertenece al curso seleccionado.");
            }

            if (attendanceDAO.findByGuard(entry.getKey()).isPresent()) {
                throw new BusinessException("La asistencia de " + details.getStudentName()
                        + " ya fue registrada para esta guardia");
            }

            attendanceDAO.create(new Attendance(entry.getKey(), entry.getValue(),
                    actor.getId()));
            saveTraces(details, entry.getValue());
        }

        private void saveTraces(GuardDetails details, AttendanceStatus status)
                throws DataAccessException {
            int guardId = details.getGuard().getId();

            OperationContextManager.recordAudit(transaction, actor,
                    new AuditEntry("REGISTRAR", ENTITY).record(guardId,
                    "Asistencia registrada: " + status + "."));
            OperationContextManager.recordNotice(transaction,
                    new NoticeEntry(details.getStudentId(), "Asistencia registrada", ENTITY)
                    .reference(guardId, "Se registró tu asistencia del "
                    + details.getGuard().getDate() + ": " + status + "."));
        }
    }
}
