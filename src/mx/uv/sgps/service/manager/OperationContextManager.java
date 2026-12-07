package mx.uv.sgps.service.manager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.dao.AuditLogDAO;
import mx.uv.sgps.model.dao.CourseDetailsDAO;
import mx.uv.sgps.model.dao.NotificationDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.Notification;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.utils.TextNormalizer;

/**
 *
 * @author brian
 */
public final class OperationContextManager {

    private static final int SUCCESS = 1;

    private OperationContextManager() {
    }

    public static User requireActor(DatabaseTransaction transaction, String message,
            UserRole... allowedRoles) throws BusinessException, DataAccessException {
        User session = UserSessionManager.getCurrentUser();

        if (session == null || !Arrays.asList(allowedRoles).contains(session.getRole())) {
            throw new BusinessException(message);
        }

        Optional<User> actor = new UserDAO(transaction).findById(session.getId());

        if (!actor.isPresent() || actor.get().getRole() != session.getRole()
                || actor.get().getStatus() != UserStatus.ACTIVO) {
            throw new BusinessException(message);
        }

        return actor.get();
    }

    public static String getFullName(User user) {
        return TextNormalizer.normalize(user.getFirstName() + " "
                + user.getPaternalSurname() + " "
                + TextNormalizer.normalize(user.getMaternalSurname()));
    }

    public static AuditLog createAudit(User actor, String action, String entity) {
        AuditLog audit = new AuditLog(actor.getId(), getFullName(actor), actor.getRole());

        audit.setAction(action);
        audit.setEntity(entity);

        return audit;
    }

    public static void saveAudit(DatabaseTransaction transaction, AuditLog audit)
            throws DataAccessException {
        if (new AuditLogDAO(transaction).create(audit) != SUCCESS) {
            throw new DataAccessException("No se pudo registrar la auditoría.", null);
        }
    }

    public static Notification createNotification(int userId, String title, String entity) {
        Notification notification = new Notification(userId, title, entity);

        notification.setReferenceType(entity);

        return notification;
    }

    public static void saveNotification(DatabaseTransaction transaction,
            Notification notification) throws DataAccessException {
        if (new NotificationDAO(transaction).create(notification) <= 0) {
            throw new DataAccessException("No se pudo registrar la notificación.", null);
        }
    }

    public static List<CourseDetails> findManagedCourses(DatabaseTransaction transaction,
            User actor) throws DataAccessException {
        CourseDetailsDAO detailsDAO = new CourseDetailsDAO(transaction);

        if (actor.getRole() == UserRole.TUTOR) {
            return detailsDAO.findActiveByTutor(actor.getId());
        }

        if (actor.getRole() == UserRole.COORDINADOR) {
            return detailsDAO.findActiveByInactiveTutors();
        }

        return new ArrayList<>();
    }

    public static CourseDetails requireManagedCourse(DatabaseTransaction transaction,
            User actor, int courseId) throws BusinessException, DataAccessException {
        for (CourseDetails details : findManagedCourses(transaction, actor)) {
            if (details.getCourse().getId() == courseId) {
                return details;
            }
        }

        throw new BusinessException("No tienes autorización para operar sobre este curso.");
    }

    public static void recordAudit(DatabaseTransaction transaction, User actor,
            AuditEntry entry) throws DataAccessException {
        AuditLog audit = createAudit(actor, entry.action, entry.entity);

        audit.setRecordId(entry.recordId);
        audit.setDetail(entry.detail);
        saveAudit(transaction, audit);
    }

    public static void recordNotice(DatabaseTransaction transaction, NoticeEntry entry)
            throws DataAccessException {
        Notification notification = createNotification(entry.userId, entry.title,
                entry.entity);

        notification.setReferenceId(entry.referenceId);
        notification.setMessage(entry.message);
        saveNotification(transaction, notification);
    }

    public static final class AuditEntry {

        private final String action;
        private final String entity;
        private int recordId;
        private String detail;

        public AuditEntry(String action, String entity) {
            this.action = action;
            this.entity = entity;
        }

        public AuditEntry record(int recordId, String detail) {
            this.recordId = recordId;
            this.detail = detail;

            return this;
        }
    }

    public static final class NoticeEntry {

        private final int userId;
        private final String title;
        private final String entity;
        private int referenceId;
        private String message;

        public NoticeEntry(int userId, String title, String entity) {
            this.userId = userId;
            this.title = title;
            this.entity = entity;
        }

        public NoticeEntry reference(int referenceId, String message) {
            this.referenceId = referenceId;
            this.message = message;

            return this;
        }
    }
}
