package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;

import mx.uv.sgps.model.dao.AccountTokenDAO;
import mx.uv.sgps.model.dao.AuditLogDAO;
import mx.uv.sgps.model.dao.TutorDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.InputValidation;
import mx.uv.sgps.model.validation.TutorValidation;
import mx.uv.sgps.model.validation.UserValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAccountTokenDAO;
import mx.uv.sgps.service.interfaces.IAuditLogDAO;
import mx.uv.sgps.service.interfaces.ITutorDAO;
import mx.uv.sgps.service.interfaces.IUserDAO;
import mx.uv.sgps.utils.PasswordSecurity;
import mx.uv.sgps.utils.TextNormalizer;

public class TutorManager {
    private static final int SUCCESS = 1;
    private static final int EXISTS = 1;
    private static final int MYSQL_DUPLICATE_KEY = 1062;
    private static final String AUDIT_ENTITY = "TUTOR";
    private static final String REGISTER_ACTION = "REGISTRAR";
    private static final String DUPLICATE_MESSAGE = "Registro duplicado, revisa la información";
    private static final String MAIL_FAILURE =
            "Registro exitoso, pero no fue posible enviar el correo de activación.";
    private static final String PERMISSION_MESSAGE =
            "No tienes permiso para gestionar tutores.";

    private final AccountAccessManager accountAccessManager;

    public TutorManager(AccountAccessManager accountAccessManager) {
        this.accountAccessManager = Objects.requireNonNull(accountAccessManager);
    }

    public boolean register(Tutor tutor) throws BusinessException, ServiceException {
        User user = requireTutorData(tutor);
        normalizeTutorData(tutor);
        validateRegistration(tutor);
        user.setRole(UserRole.TUTOR);
        user.setStatus(UserStatus.PENDIENTE);

        String token;
        int userId;
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireOperator(transaction);
            token = PasswordSecurity.generateToken();
            userId = registerData(tutor, token, transaction);
            saveAudit(transaction, buildAudit(actor, REGISTER_ACTION, userId));
            transaction.commit();
        } catch (SQLException | DataAccessException | IllegalStateException exception) {
            if (isDuplicateKey(exception) && registrationExists(tutor)) {
                throw new BusinessException(DUPLICATE_MESSAGE);
            }
            throw new ServiceException("No se pudo registrar el tutor.", exception);
        }

        tutor.setUserId(userId);
        user.setId(userId);
        try {
            accountAccessManager.sendActivationEmail(user.getInstitutionalEmail(), token);
        } catch (ServiceException exception) {
            throw new ServiceException(MAIL_FAILURE, exception);
        }
        return true;
    }

    public boolean retryActivationEmail(int userId)
            throws BusinessException, ServiceException {
        Tutor tutor = findById(userId);
        accountAccessManager.retryActivationEmail(tutor.getUser());
        return true;
    }

    public List<Tutor> findAll() throws BusinessException, ServiceException {
        return search("");
    }

    public List<Tutor> search(String searchTerm) throws BusinessException, ServiceException {
        String criterion = TextNormalizer.normalize(searchTerm);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            ITutorDAO tutorDAO = new TutorDAO(transaction);
            List<Tutor> tutors;
            if (criterion.isEmpty()) {
                tutors = tutorDAO.findAll();
            } else {
                tutors = tutorDAO.search(criterion);
            }
            transaction.commit();
            return tutors;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudieron consultar los tutores.", exception);
        }
    }

    public Tutor findById(int userId) throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            Tutor tutor = requireTutor(userId, new TutorDAO(transaction));
            transaction.commit();
            return tutor;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudo consultar el tutor.", exception);
        }
    }

    private int registerData(Tutor tutor, String token, DatabaseTransaction transaction)
            throws DataAccessException, BusinessException {
        IUserDAO userDAO = new UserDAO(transaction);
        ITutorDAO tutorDAO = new TutorDAO(transaction);
        IAccountTokenDAO tokenDAO = new AccountTokenDAO(transaction);
        if (userDAO.existsByEmail(tutor.getUser().getInstitutionalEmail()) == EXISTS
                || tutorDAO.existsByPersonnelNumber(tutor.getPersonnelNumber())) {
            throw new BusinessException(DUPLICATE_MESSAGE);
        }
        int userId = userDAO.create(tutor.getUser());
        if (!InputValidation.isPositive(userId)) {
            throw new DataAccessException("No se obtuvo el identificador del usuario.", null);
        }
        Tutor registered = new Tutor(userId, tutor.getPersonnelNumber());
        requireSuccess(tutorDAO.create(registered));
        AccountToken accountToken = new AccountToken(userId,
                PasswordSecurity.hashToken(token), TokenPurpose.ACTIVATION);
        requireSuccess(tokenDAO.create(accountToken));
        return userId;
    }

    private User requireOperator(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        User session = UserSessionManager.getCurrentUser();
        if (!InputValidation.isNotNull(session)
                || session.getRole() != UserRole.PERSONAL_ADMINISTRATIVO) {
            throw new BusinessException(PERMISSION_MESSAGE);
        }
        IUserDAO userDAO = new UserDAO(transaction);
        Optional<User> actor = userDAO.findById(session.getId());
        if (!actor.isPresent() || !isActiveOperator(actor.get())) {
            throw new BusinessException(PERMISSION_MESSAGE);
        }
        return actor.get();
    }

    private boolean isActiveOperator(User user) {
        return user.getRole() == UserRole.PERSONAL_ADMINISTRATIVO
                && user.getStatus() == UserStatus.ACTIVO;
    }

    private Tutor requireTutor(int userId, ITutorDAO tutorDAO)
            throws BusinessException, DataAccessException {
        if (!InputValidation.isPositive(userId)) {
            throw new BusinessException("Selecciona un tutor.");
        }
        Optional<Tutor> tutor = tutorDAO.findById(userId);
        if (!tutor.isPresent() || tutor.get().getUser().getRole() != UserRole.TUTOR) {
            throw new BusinessException("El tutor seleccionado no existe.");
        }
        return tutor.get();
    }

    private User requireTutorData(Tutor tutor) throws BusinessException {
        if (!InputValidation.isNotNull(tutor) || !InputValidation.isNotNull(tutor.getUser())) {
            throw new BusinessException("Los datos del tutor son obligatorios.");
        }
        return tutor.getUser();
    }

    private void normalizeTutorData(Tutor tutor) {
        User user = tutor.getUser();
        user.setFirstName(TextNormalizer.normalize(user.getFirstName()));
        user.setPaternalSurname(TextNormalizer.normalize(user.getPaternalSurname()));
        String maternalSurname = TextNormalizer.normalize(user.getMaternalSurname());
        if (maternalSurname.isEmpty()) {
            user.setMaternalSurname(null);
        } else {
            user.setMaternalSurname(maternalSurname);
        }
        user.setInstitutionalEmail(TextNormalizer.normalize(user.getInstitutionalEmail()));
        tutor.setPersonnelNumber(TextNormalizer.normalize(tutor.getPersonnelNumber()));
    }

    private void validateRegistration(Tutor tutor) throws BusinessException {
        StringJoiner errors = collectNameErrors(tutor);
        if (!UserValidation.isValidInstitutionalEmail(tutor.getUser().getInstitutionalEmail())) {
            errors.add("El correo institucional no es válido.");
        }
        if (!TutorValidation.isValidPersonnelNumber(tutor.getPersonnelNumber())) {
            errors.add("El número de personal debe contener entre 1 y 6 dígitos.");
        }
        rejectInvalidData(errors);
    }

    private StringJoiner collectNameErrors(Tutor tutor) {
        User user = tutor.getUser();
        StringJoiner errors = new StringJoiner("\n");
        if (!UserValidation.isValidFirstName(user.getFirstName())) {
            errors.add("El nombre ingresado no es válido.");
        }
        if (!UserValidation.isValidPaternalSurname(user.getPaternalSurname())) {
            errors.add("El apellido paterno no es válido.");
        }
        if (!UserValidation.isValidMaternalSurname(user.getMaternalSurname())) {
            errors.add("El apellido materno no es válido.");
        }
        return errors;
    }

    private void rejectInvalidData(StringJoiner errors) throws BusinessException {
        if (errors.length() > 0) {
            throw new BusinessException(errors.toString());
        }
    }

    private AuditLog buildAudit(User actor, String action, int recordId) {
        String actorName = TextNormalizer.normalize(actor.getFirstName() + " "
                + actor.getPaternalSurname() + " "
                + TextNormalizer.normalize(actor.getMaternalSurname()));
        AuditLog audit = new AuditLog(actor.getId(), actorName, actor.getRole());
        audit.setAction(action);
        audit.setEntity(AUDIT_ENTITY);
        audit.setRecordId(recordId);
        audit.setDetail(action + " de tutor.");
        return audit;
    }

    private void saveAudit(DatabaseTransaction transaction, AuditLog audit)
            throws DataAccessException {
        IAuditLogDAO auditDAO = new AuditLogDAO(transaction);
        requireSuccess(auditDAO.create(audit));
    }

    private void requireSuccess(int result) throws DataAccessException {
        if (result != SUCCESS) {
            throw new DataAccessException("No se pudo completar la operación de persistencia.", null);
        }
    }

    private boolean isDuplicateKey(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof SQLException && ((SQLException) cause).getErrorCode() == MYSQL_DUPLICATE_KEY) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private boolean registrationExists(Tutor tutor) throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            IUserDAO userDAO = new UserDAO(transaction);
            ITutorDAO tutorDAO = new TutorDAO(transaction);
            boolean exists = userDAO.existsByEmail(tutor.getUser().getInstitutionalEmail()) == EXISTS
                    || tutorDAO.existsByPersonnelNumber(tutor.getPersonnelNumber());
            transaction.commit();
            return exists;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudieron verificar los datos del tutor.", exception);
        }
    }
}
