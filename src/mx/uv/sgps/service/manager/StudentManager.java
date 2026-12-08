package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;

import mx.uv.sgps.model.dao.AccountTokenDAO;
import mx.uv.sgps.model.dao.AuditLogDAO;
import mx.uv.sgps.model.dao.LoginDAO;
import mx.uv.sgps.model.dao.StudentDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.InputValidation;
import mx.uv.sgps.model.validation.StudentValidation;
import mx.uv.sgps.model.validation.UserValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAccountTokenDAO;
import mx.uv.sgps.service.interfaces.IAuditLogDAO;
import mx.uv.sgps.service.interfaces.ILoginDAO;
import mx.uv.sgps.service.interfaces.IStudentDAO;
import mx.uv.sgps.service.interfaces.IUserDAO;
import mx.uv.sgps.utils.PasswordSecurity;
import mx.uv.sgps.utils.TextNormalizer;

public class StudentManager {
    private static final int SUCCESS = 1;
    private static final int EXISTS = 1;
    private static final int MYSQL_DUPLICATE_KEY = 1062;
    private static final String AUDIT_ENTITY = "ESTUDIANTE";
    private static final String REGISTER_ACTION = "REGISTRAR";
    private static final String UPDATE_ACTION = "MODIFICAR";
    private static final String STATUS_ACTION = "CAMBIAR_ESTADO";
    private static final String DUPLICATE_MESSAGE = "Registro duplicado, revisa la información";
    private static final String MAIL_FAILURE =
            "Registro exitoso, pero no fue posible enviar el correo de activación.";
    private static final String PERMISSION_MESSAGE =
            "No tienes permiso para gestionar estudiantes.";

    private final AccountAccessManager accountAccessManager;

    public StudentManager(AccountAccessManager accountAccessManager) {
        this.accountAccessManager = Objects.requireNonNull(accountAccessManager);
    }

    public boolean register(Student student) throws BusinessException, ServiceException {
        User user = requireStudentData(student);
        normalizeStudentData(student);
        validateRegistration(student);
        user.setRole(UserRole.ESTUDIANTE);
        user.setStatus(UserStatus.PENDIENTE);

        String token;
        int userId;
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireOperator(transaction);
            token = PasswordSecurity.generateToken();
            userId = registerData(student, token, transaction);
            saveAudit(transaction, buildAudit(actor, REGISTER_ACTION, userId));
            transaction.commit();
        } catch (SQLException | DataAccessException | IllegalStateException exception) {
            if (isDuplicateKey(exception) && registrationExists(student)) {
                throw new BusinessException(DUPLICATE_MESSAGE);
            }
            throw new ServiceException("No se pudo registrar el estudiante.", exception);
        }

        student.setUserId(userId);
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
        Student student = findById(userId);
        accountAccessManager.retryActivationEmail(student.getUser());
        return true;
    }

    public List<Student> findAll() throws BusinessException, ServiceException {
        return search("");
    }

    public List<Student> search(String searchTerm) throws BusinessException, ServiceException {
        String criterion = TextNormalizer.normalize(searchTerm);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            IStudentDAO studentDAO = new StudentDAO(transaction);
            List<Student> students;
            if (criterion.isEmpty()) {
                students = studentDAO.findAll();
            } else {
                students = studentDAO.search(criterion);
            }
            transaction.commit();
            return students;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudieron consultar los estudiantes.", exception);
        }
    }

    public Student findById(int userId) throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            Student student = requireStudent(userId, new StudentDAO(transaction));
            transaction.commit();
            return student;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudo consultar el estudiante.", exception);
        }
    }

    public void update(Student student) throws BusinessException, ServiceException {
        requireStudentData(student);
        normalizeStudentData(student);
        validateEditableData(student);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireOperator(transaction);
            IStudentDAO studentDAO = new StudentDAO(transaction);
            Student stored = requireStudent(student.getUserId(), studentDAO);
            validateImmutableFields(student, stored);
            User user = lockStudent(stored, transaction).getUser();
            updateData(student, user, transaction);
            saveAudit(transaction, buildAudit(actor, UPDATE_ACTION, user.getId()));
            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudo modificar el estudiante.", exception);
        }
    }

    public UserStatus changeStatus(int userId, UserStatus requestedStatus)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireOperator(transaction);
            Student student = requireStudent(userId, new StudentDAO(transaction));
            LoginCredentials credentials = lockStudent(student, transaction);
            UserStatus previousStatus = credentials.getUser().getStatus();
            UserStatus newStatus = resolveStatus(credentials, requestedStatus);
            IUserDAO userDAO = new UserDAO(transaction);
            requireSuccess(userDAO.updateStatus(userId, newStatus));
            AuditLog audit = buildAudit(actor, STATUS_ACTION, userId);
            audit.setDetail("Estado: " + previousStatus + " a " + newStatus);
            saveAudit(transaction, audit);
            transaction.commit();
            return newStatus;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudo cambiar el estado del estudiante.", exception);
        }
    }

    private int registerData(Student student, String token, DatabaseTransaction transaction)
            throws DataAccessException, BusinessException {
        IUserDAO userDAO = new UserDAO(transaction);
        IStudentDAO studentDAO = new StudentDAO(transaction);
        IAccountTokenDAO tokenDAO = new AccountTokenDAO(transaction);
        if (userDAO.existsByEmail(student.getUser().getInstitutionalEmail()) == EXISTS
                || studentDAO.existsByEnrollmentNumber(student.getEnrollmentNumber())) {
            throw new BusinessException(DUPLICATE_MESSAGE);
        }
        int userId = userDAO.create(student.getUser());
        if (!InputValidation.isPositive(userId)) {
            throw new DataAccessException("No se obtuvo el identificador del usuario.", null);
        }
        Student registered = new Student(userId, student.getEnrollmentNumber(),
                student.getEducationalInstitution());
        requireSuccess(studentDAO.create(registered));
        AccountToken accountToken = new AccountToken(userId,
                PasswordSecurity.hashToken(token), TokenPurpose.ACTIVATION);
        requireSuccess(tokenDAO.create(accountToken));
        return userId;
    }

    private void updateData(Student student, User user, DatabaseTransaction transaction)
            throws DataAccessException {
        IUserDAO userDAO = new UserDAO(transaction);
        IStudentDAO studentDAO = new StudentDAO(transaction);
        User edited = student.getUser();
        user.setFirstName(edited.getFirstName());
        user.setPaternalSurname(edited.getPaternalSurname());
        user.setMaternalSurname(edited.getMaternalSurname());
        requireSuccess(userDAO.update(user));
        requireSuccess(studentDAO.update(student));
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

    private Student requireStudent(int userId, IStudentDAO studentDAO)
            throws BusinessException, DataAccessException {
        if (!InputValidation.isPositive(userId)) {
            throw new BusinessException("Selecciona un estudiante.");
        }
        Optional<Student> student = studentDAO.findById(userId);
        if (!student.isPresent() || student.get().getUser().getRole() != UserRole.ESTUDIANTE) {
            throw new BusinessException("El estudiante seleccionado no existe.");
        }
        return student.get();
    }

    private LoginCredentials lockStudent(Student student, DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        ILoginDAO loginDAO = new LoginDAO(transaction);
        Optional<LoginCredentials> credentials = loginDAO.findByEmail(
                student.getUser().getInstitutionalEmail());
        if (!credentials.isPresent()) {
            throw new BusinessException("La cuenta seleccionada no existe.");
        }
        User user = credentials.get().getUser();
        if (user.getId() != student.getUserId() || user.getRole() != UserRole.ESTUDIANTE) {
            throw new BusinessException("La cuenta no corresponde a un estudiante.");
        }
        return credentials.get();
    }

    private User requireStudentData(Student student) throws BusinessException {
        if (!InputValidation.isNotNull(student) || !InputValidation.isNotNull(student.getUser())) {
            throw new BusinessException("Los datos del estudiante son obligatorios.");
        }
        return student.getUser();
    }

    private void normalizeStudentData(Student student) {
        User user = student.getUser();
        user.setFirstName(TextNormalizer.normalize(user.getFirstName()));
        user.setPaternalSurname(TextNormalizer.normalize(user.getPaternalSurname()));
        String maternalSurname = TextNormalizer.normalize(user.getMaternalSurname());
        if (maternalSurname.isEmpty()) {
            user.setMaternalSurname(null);
        } else {
            user.setMaternalSurname(maternalSurname);
        }
        user.setInstitutionalEmail(TextNormalizer.normalize(user.getInstitutionalEmail()));
        student.setEnrollmentNumber(TextNormalizer.normalize(student.getEnrollmentNumber()));
        student.setEducationalInstitution(TextNormalizer.normalize(student.getEducationalInstitution()));
    }

    private void validateRegistration(Student student) throws BusinessException {
        StringJoiner errors = collectEditableErrors(student);
        if (!UserValidation.isValidInstitutionalEmail(student.getUser().getInstitutionalEmail())) {
            errors.add("El correo institucional no es válido.");
        }
        if (!StudentValidation.isValidEnrollmentNumber(student.getEnrollmentNumber())) {
            errors.add("La matrícula debe contener entre 1 y 10 caracteres alfanuméricos.");
        }
        rejectInvalidData(errors);
    }

    private void validateEditableData(Student student) throws BusinessException {
        rejectInvalidData(collectEditableErrors(student));
    }

    private StringJoiner collectEditableErrors(Student student) {
        User user = student.getUser();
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
        if (!StudentValidation.isValidEducationalInstitution(student.getEducationalInstitution())) {
            errors.add("La institución educativa es obligatoria (máximo 255 caracteres).");
        }
        return errors;
    }

    private void rejectInvalidData(StringJoiner errors) throws BusinessException {
        if (errors.length() > 0) {
            throw new BusinessException(errors.toString());
        }
    }

    private void validateImmutableFields(Student edited, Student stored)
            throws BusinessException {
        if (!Objects.equals(edited.getEnrollmentNumber(), stored.getEnrollmentNumber())
                || !Objects.equals(edited.getUser().getInstitutionalEmail(),
                        stored.getUser().getInstitutionalEmail())) {
            throw new BusinessException("Los identificadores institucionales no se pueden modificar");
        }
    }

    private UserStatus resolveStatus(LoginCredentials credentials, UserStatus requestedStatus)
            throws BusinessException {
        UserStatus current = credentials.getUser().getStatus();
        if (current == UserStatus.BLOQUEADO) {
            throw new BusinessException("El bloqueo temporal no se gestiona desde esta opción.");
        }
        if (requestedStatus == UserStatus.INACTIVO && current != UserStatus.INACTIVO) {
            return UserStatus.INACTIVO;
        }
        if (requestedStatus == UserStatus.ACTIVO && current == UserStatus.INACTIVO) {
            if (credentials.getPasswordHash() != null) {
                return UserStatus.ACTIVO;
            }
            return UserStatus.PENDIENTE;
        }
        throw new BusinessException("El cambio de estado solicitado no es válido.");
    }

    private AuditLog buildAudit(User actor, String action, int recordId) {
        String actorName = TextNormalizer.normalize(actor.getFirstName() + " "
                + actor.getPaternalSurname() + " "
                + TextNormalizer.normalize(actor.getMaternalSurname()));
        AuditLog audit = new AuditLog(actor.getId(), actorName, actor.getRole());
        audit.setAction(action);
        audit.setEntity(AUDIT_ENTITY);
        audit.setRecordId(recordId);
        audit.setDetail(action + " de estudiante.");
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

    private boolean registrationExists(Student student) throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            IUserDAO userDAO = new UserDAO(transaction);
            IStudentDAO studentDAO = new StudentDAO(transaction);
            boolean exists = userDAO.existsByEmail(student.getUser().getInstitutionalEmail()) == EXISTS
                    || studentDAO.existsByEnrollmentNumber(student.getEnrollmentNumber());
            transaction.commit();
            return exists;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException("No se pudieron verificar los datos del estudiante.", exception);
        }
    }
}
