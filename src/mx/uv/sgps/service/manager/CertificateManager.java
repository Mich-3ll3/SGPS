package mx.uv.sgps.service.manager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.dao.AuditLogDAO;
import mx.uv.sgps.model.dao.CertificateDAO;
import mx.uv.sgps.model.dao.NotificationDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.Certificate;
import mx.uv.sgps.model.pojo.CertificateReviewDetails;
import mx.uv.sgps.model.pojo.CertificateStatus;
import mx.uv.sgps.model.pojo.Notification;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.CertificateValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.ICertificateDAO;
import mx.uv.sgps.utils.TextNormalizer;

public class CertificateManager {
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR = "No tienes permiso para validar constancias.";
    private static final String ENTITY = "CONSTANCIA";

    public List<CertificateReviewDetails> searchPending(String criterion)
            throws BusinessException, ServiceException {
        String search = TextNormalizer.normalize(criterion);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireCoordinator(transaction);
            ICertificateDAO dao = new CertificateDAO(transaction);
            List<CertificateReviewDetails> details;
            if (search.isEmpty()) {
                details = dao.findAllPendingReviewDetails();
            } else {
                details = dao.searchPendingReviewDetails(search);
            }
            transaction.commit();
            return details;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public CertificateReviewDetails findReviewDetails(int id)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireCoordinator(transaction);
            ICertificateDAO dao = new CertificateDAO(transaction);
            CertificateReviewDetails details = requireDetails(dao, id);
            if (details.getCertificate().getStatus() != CertificateStatus.EN_REVISION) {
                throw new AlreadyReviewedException();
            }
            transaction.commit();
            return details;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void validate(int id, CertificateStatus decision, String comment)
            throws BusinessException, ServiceException {
        String normalizedComment = TextNormalizer.normalize(comment);
        validateInput(id, decision, normalizedComment);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireCoordinator(transaction);
            ICertificateDAO dao = new CertificateDAO(transaction);
            Certificate certificate = lockPending(dao, id);
            verifyApproval(dao, certificate, decision);
            CertificateReviewDetails details = requireDetails(dao, id);
            certificate.setStatus(decision);
            certificate.setReviewComment(normalizedComment);
            certificate.setReviewerId(actor.getId());
            if (dao.validate(certificate) != 1) {
                throw new DataAccessException("No se guardó el dictamen.", null);
            }
            saveAudit(transaction, actor, certificate);
            notifyStudent(transaction, details, certificate);
            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public BigDecimal getAccreditedHours(int studentId)
            throws BusinessException, ServiceException {
        if (studentId <= 0) {
            throw new BusinessException("Selecciona un estudiante.");
        }
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireCoordinator(transaction);
            BigDecimal hours = new CertificateDAO(transaction).sumAccreditedHours(studentId);
            transaction.commit();
            return hours;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private void validateInput(int id, CertificateStatus decision, String comment)
            throws BusinessException {
        if (id <= 0 || !CertificateValidation.isValidDecision(decision) || comment.isEmpty()) {
            throw new BusinessException("Debes completar los datos faltantes para enviar");
        }
        if (!CertificateValidation.isValidComment(comment)) {
            throw new BusinessException("El comentario no debe superar los 2000 caracteres.");
        }
    }

    private User requireCoordinator(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        User session = UserSessionManager.getCurrentUser();
        if (session == null || session.getRole() != UserRole.COORDINADOR) {
            throw new BusinessException(PERMISSION_ERROR);
        }
        Optional<User> actor = new UserDAO(transaction).findById(session.getId());
        if (!actor.isPresent() || actor.get().getRole() != UserRole.COORDINADOR
                || actor.get().getStatus() != UserStatus.ACTIVO) {
            throw new BusinessException(PERMISSION_ERROR);
        }
        return actor.get();
    }

    private CertificateReviewDetails requireDetails(ICertificateDAO dao, int id)
            throws DataAccessException, BusinessException {
        Optional<CertificateReviewDetails> details = dao.findReviewDetailsById(id);
        if (!details.isPresent()) {
            throw new AlreadyReviewedException();
        }
        return details.get();
    }

    private Certificate lockPending(ICertificateDAO dao, int id)
            throws DataAccessException, BusinessException {
        Optional<Certificate> certificate = dao.findByIdForUpdate(id);
        if (!certificate.isPresent() || certificate.get().getStatus() != CertificateStatus.EN_REVISION) {
            throw new AlreadyReviewedException();
        }
        return certificate.get();
    }

    private void verifyApproval(ICertificateDAO dao, Certificate certificate, CertificateStatus decision)
            throws DataAccessException, BusinessException {
        if (decision == CertificateStatus.APROBADA
                && !dao.isEnrollmentApproved(certificate.getEnrollmentId())) {
            throw new BusinessException("No es posible aprobar la constancia porque el curso no se encuentra aprobado");
        }
    }

    private void saveAudit(DatabaseTransaction transaction, User actor, Certificate certificate)
            throws DataAccessException {
        String name = TextNormalizer.normalize(actor.getFirstName() + " "
                + actor.getPaternalSurname() + " " + TextNormalizer.normalize(actor.getMaternalSurname()));
        AuditLog audit = new AuditLog(actor.getId(), name, actor.getRole());
        audit.setEntity(ENTITY);
        audit.setAction("VALIDAR");
        audit.setRecordId(certificate.getId());
        audit.setDetail("Dictamen: " + certificate.getStatus().name());
        if (new AuditLogDAO(transaction).create(audit) != 1) {
            throw new DataAccessException("No se guardó la auditoría.", null);
        }
    }

    private void notifyStudent(DatabaseTransaction transaction, CertificateReviewDetails details,
            Certificate certificate) throws DataAccessException {
        Notification notification = new Notification(details.getStudentId(), "Dictamen de constancia", ENTITY);
        notification.setReferenceType(ENTITY);
        notification.setReferenceId(certificate.getId());
        notification.setMessage("Curso: " + details.getCourseName() + ". Dictamen: "
                + certificate.getStatus().name() + ". Comentarios: " + certificate.getReviewComment());
        if (new NotificationDAO(transaction).create(notification) <= 0) {
            throw new DataAccessException("No se registró la notificación.", null);
        }
    }

    public static final class AlreadyReviewedException extends BusinessException {
        public AlreadyReviewedException() {
            super("La constancia ya fue evaluada");
        }
    }
}
