package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.mail.MessagingException;

import mx.uv.sgps.model.dao.AreaAssignmentDAO;
import mx.uv.sgps.model.dao.AreaDAO;
import mx.uv.sgps.model.dao.EnrollmentDAO;
import mx.uv.sgps.model.dao.StudentDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.AreaAssignment;
import mx.uv.sgps.model.pojo.EnrollmentStatus;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.StudentAreaSummary;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAreaAssignmentDAO;
import mx.uv.sgps.service.interfaces.IAreaDAO;
import mx.uv.sgps.service.manager.OperationContextManager.AuditEntry;
import mx.uv.sgps.service.manager.OperationContextManager.NoticeEntry;
import mx.uv.sgps.utils.EmailService;
import mx.uv.sgps.utils.TextNormalizer;

/**
 *
 * @author brian
 */
public class AreaAssignmentManager {

    private static final Logger LOGGER =
            Logger.getLogger(AreaAssignmentManager.class.getName());

    private static final String ENTITY = "ASIGNACION_AREA";
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR = "No tienes permiso para asignar áreas.";
    private static final String CLOSURE_REASON = "Reasignación de área";
    private static final String INACTIVE_AREA_ERROR =
            "No se permiten asignaciones ni reasignaciones hacia áreas inactivas";
    private static final String UNAVAILABLE_STUDENT_ERROR =
            "El estudiante seleccionado no está disponible.";

    private final EmailService emailService = new EmailService();

    public List<StudentAreaSummary> searchStudents(String searchTerm)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireCoordinator(transaction);

            List<StudentAreaSummary> students = new AreaAssignmentDAO(transaction)
                    .searchActiveStudents(TextNormalizer.normalize(searchTerm));

            transaction.commit();

            return students;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<Area> findActiveAreas() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireCoordinator(transaction);

            List<Area> areas = new AreaDAO(transaction).findAllActive();

            transaction.commit();

            return areas;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void assignArea(int studentId, int areaId, String comment)
            throws BusinessException, ServiceException {
        changeArea(new AssignmentRequest(studentId, areaId, comment));
    }

    public void reassignArea(int studentId, int areaId, String comment)
            throws BusinessException, ServiceException {
        changeArea(new AssignmentRequest(studentId, areaId, comment).asReassignment());
    }

    private void changeArea(AssignmentRequest request)
            throws BusinessException, ServiceException {
        try {
            performChange(request);
        } catch (AreaWithoutCapacityException exception) {
            requestMoreCapacity(exception.getAreaName());

            throw exception;
        }
    }

    private void performChange(AssignmentRequest request)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireCoordinator(transaction);
            Area area = lockActiveArea(transaction, request.areaId);
            requireActiveStudent(transaction, request.studentId);
            IAreaAssignmentDAO assignmentDAO = new AreaAssignmentDAO(transaction);
            Optional<AreaAssignment> current =
                    assignmentDAO.lockCurrentByStudent(request.studentId);

            verifyRequest(request, current);
            verifyCapacity(assignmentDAO, area);

            if (current.isPresent()) {
                closeCurrent(transaction, actor, current.get());
            }

            request.assignmentId = assignmentDAO.create(buildAssignment(request, actor));
            request.areaName = area.getName();

            saveTraces(transaction, actor, request);
            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private User requireCoordinator(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        return OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                UserRole.COORDINADOR);
    }

    private Area lockActiveArea(DatabaseTransaction transaction, int areaId)
            throws BusinessException, DataAccessException {
        IAreaDAO areaDAO = new AreaDAO(transaction);
        Area area = areaDAO.lockById(areaId)
                .orElseThrow(() -> new BusinessException(INACTIVE_AREA_ERROR));

        if (area.getStatus() != RecordStatus.ACTIVO) {
            throw new BusinessException(INACTIVE_AREA_ERROR);
        }

        return area;
    }

    private Student requireActiveStudent(DatabaseTransaction transaction, int studentId)
            throws BusinessException, DataAccessException {
        Student student = new StudentDAO(transaction).findById(studentId)
                .orElseThrow(() -> new BusinessException(UNAVAILABLE_STUDENT_ERROR));

        if (student.getUser().getStatus() != UserStatus.ACTIVO) {
            throw new BusinessException(UNAVAILABLE_STUDENT_ERROR);
        }

        return student;
    }

    private void verifyRequest(AssignmentRequest request, Optional<AreaAssignment> current)
            throws BusinessException {
        if (!request.reassignment && current.isPresent()) {
            throw new BusinessException("El estudiante ya cuenta con un área vigente. "
                    + "Para cambiarla utilice la reasignación");
        }

        if (request.reassignment && !current.isPresent()) {
            throw new BusinessException("El estudiante no cuenta con un área vigente. "
                    + "Utilice la asignación.");
        }

        if (current.isPresent() && current.get().getAreaId() == request.areaId) {
            throw new BusinessException("El estudiante ya se encuentra asignado a esa área.");
        }
    }

    private void verifyCapacity(IAreaAssignmentDAO assignmentDAO, Area area)
            throws BusinessException, DataAccessException {
        if (assignmentDAO.countCurrentByArea(area.getId()) >= area.getCapacity()) {
            throw new AreaWithoutCapacityException(area.getName());
        }
    }

    private void closeCurrent(DatabaseTransaction transaction, User actor,
            AreaAssignment current) throws DataAccessException {
        current.setClosedBy(actor.getId());
        current.setClosureReason(CLOSURE_REASON);

        if (new AreaAssignmentDAO(transaction).close(current) <= 0) {
            throw new DataAccessException("No se cerró la asignación anterior.", null);
        }

        new EnrollmentDAO(transaction).cancelActiveByAreaAssignment(
                current.getId(), EnrollmentStatus.CANCELADA_CAMBIO_AREA);
    }

    private AreaAssignment buildAssignment(AssignmentRequest request, User actor) {
        AreaAssignment assignment =
                new AreaAssignment(request.studentId, request.areaId, actor.getId());
        String comment = TextNormalizer.normalize(request.comment);

        if (!comment.isEmpty()) {
            assignment.setComment(comment);
        }

        return assignment;
    }

    private void saveTraces(DatabaseTransaction transaction, User actor,
            AssignmentRequest request) throws DataAccessException {
        String action = "ASIGNAR";

        if (request.reassignment) {
            action = "REASIGNAR";
        }

        OperationContextManager.recordAudit(transaction, actor,
                new AuditEntry(action, ENTITY).record(request.assignmentId,
                "Asignación de área al estudiante registrada en su historial."));
        OperationContextManager.recordNotice(transaction,
                new NoticeEntry(request.studentId, "Asignación de área", ENTITY)
                .reference(request.assignmentId,
                "Se te asignó el área " + request.areaName + "."));
    }

    private void requestMoreCapacity(String areaName) {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            List<String> recipients = new UserDAO(transaction)
                    .findActiveEmailsByRole(UserRole.PERSONAL_ADMINISTRATIVO);

            transaction.commit();

            for (String recipient : recipients) {
                emailService.sendNotice(recipient, "Solicitud de cupo en área",
                        "El área " + areaName + " alcanzó su cupo máximo. "
                        + "Se solicita abrir más cupos para continuar con las asignaciones.");
            }
        } catch (SQLException | DataAccessException | MessagingException exception) {
            LOGGER.log(Level.WARNING,
                    "No fue posible enviar la solicitud de cupo al personal administrativo.",
                    exception);
        }
    }

    public static final class AreaWithoutCapacityException extends BusinessException {

        private static final long serialVersionUID = 1L;

        private final String areaName;

        public AreaWithoutCapacityException(String areaName) {
            super("No es posible asignar al estudiante porque el área " + areaName
                    + " no tiene cupo disponible");
            this.areaName = areaName;
        }

        public String getAreaName() {
            return areaName;
        }
    }

    private static final class AssignmentRequest {

        private final int studentId;
        private final int areaId;
        private final String comment;
        private boolean reassignment;
        private int assignmentId;
        private String areaName;

        private AssignmentRequest(int studentId, int areaId, String comment) {
            this.studentId = studentId;
            this.areaId = areaId;
            this.comment = comment;
        }

        private AssignmentRequest asReassignment() {
            reassignment = true;

            return this;
        }
    }
}
