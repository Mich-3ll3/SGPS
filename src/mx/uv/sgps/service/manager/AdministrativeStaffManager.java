package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;

import mx.uv.sgps.model.dao.AccountTokenDAO;
import mx.uv.sgps.model.dao.AdministrativeStaffDAO;
import mx.uv.sgps.model.dao.AuditLogDAO;
import mx.uv.sgps.model.dao.LoginDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.AdministrativeStaff;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.AdministrativeStaffValidation;
import mx.uv.sgps.model.validation.InputValidation;
import mx.uv.sgps.model.validation.UserValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAccountTokenDAO;
import mx.uv.sgps.service.interfaces.IAdministrativeStaffDAO;
import mx.uv.sgps.service.interfaces.IAuditLogDAO;
import mx.uv.sgps.service.interfaces.ILoginDAO;
import mx.uv.sgps.service.interfaces.IUserDAO;
import mx.uv.sgps.utils.PasswordSecurity;
import mx.uv.sgps.utils.TextNormalizer;

/**
 *
 * @author m1ch3
 */

public class AdministrativeStaffManager {

    private static final int SUCCESS = 1;
    private static final int EXISTS = 1;

    private static final String AUDIT_ENTITY = "PERSONAL_ADMINISTRATIVO";
    private static final String REGISTER_ACTION = "REGISTRAR";
    private static final String UPDATE_ACTION = "MODIFICAR";
    private static final String STATUS_ACTION = "CAMBIAR_ESTADO";

    private final IAdministrativeStaffDAO administrativeStaffDAO;
    private final AccountAccessManager accountAccessManager;

    public AdministrativeStaffManager(
            IAdministrativeStaffDAO administrativeStaffDAO,
            AccountAccessManager accountAccessManager) {

        this.administrativeStaffDAO = Objects.requireNonNull(administrativeStaffDAO);
        this.accountAccessManager = Objects.requireNonNull(accountAccessManager);
    }

    public boolean register(AdministrativeStaff staff) throws BusinessException, ServiceException {

        String token;

        try {
            User administrator = requireAdministrator();
            User user = requireStaffData(staff);

            normalizeUserData(user);

            user.setInstitutionalEmail(TextNormalizer.normalize(user.getInstitutionalEmail()));

            staff.setPersonnelNumber(TextNormalizer.normalize(staff.getPersonnelNumber()));

            validateRegistration(staff);
            prepareUserForRegistration(user);

            token = PasswordSecurity.generateToken();

            int userId = registerData(staff, token, administrator);

            staff.setUserId(userId);
            user.setId(userId);

        } catch (SQLException | DataAccessException| IllegalStateException exception) {

            throw new ServiceException("No se pudo registrar el personal administrativo.",
                    exception);
        }

        try {
            accountAccessManager.sendActivationEmail(staff.getUser().getInstitutionalEmail(), 
                    token);

        } catch (ServiceException exception) {
            throw new ServiceException(
                    "Registro exitoso, pero no fue posible enviar "
                    + "el correo de activación.", exception);
        }

        return true;
    }

    public boolean retryActivationEmail(int userId) throws BusinessException, ServiceException {

        try {
            requireAdministrator();

            User user = requireStaff(userId).getUser();

            accountAccessManager.retryActivationEmail(user);

            return true;

        } catch (DataAccessException exception) {
            throw new ServiceException(
                    "No se pudo consultar el personal administrativo.",
                    exception);
        }
    }

    public List<AdministrativeStaff> findAll() throws BusinessException, ServiceException {

        try {
            requireAdministrator();

            return administrativeStaffDAO.findAll();

        } catch (DataAccessException exception) {
            throw new ServiceException(
                    "No se pudo consultar el personal administrativo.",
                    exception);
        }
    }

    public List<AdministrativeStaff> search(String searchTerm) throws BusinessException, 
            ServiceException {

        String criterion = TextNormalizer.normalize(searchTerm);

        try {
            requireAdministrator();

            if (criterion.isEmpty()) {
                return administrativeStaffDAO.findAll();
            }

            return administrativeStaffDAO.search(criterion);

        } catch (DataAccessException exception) {
            throw new ServiceException(
                    "No se pudo buscar personal administrativo.",
                    exception);
        }
    }

    public AdministrativeStaff findById(int userId) throws BusinessException, ServiceException {

        try {
            requireAdministrator();

            return requireStaff(userId);

        } catch (DataAccessException exception) {
            throw new ServiceException(
                    "No se pudo consultar el registro seleccionado.",
                    exception);
        }
    }

    public void update(AdministrativeStaff staff)
            throws BusinessException, ServiceException {

        try {
            User administrator = requireAdministrator();
            User editedUser = requireStaffData(staff);

            normalizeUserData(editedUser);
            validateUserNames(editedUser);

            AdministrativeStaff stored =
                    requireStaff(staff.getUserId());

            validateImmutableFields(staff, stored);

            updateData(editedUser, stored, administrator);

        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(
                    "No se pudo modificar el personal administrativo.",
                    exception);
        }
    }

    public UserStatus changeStatus(int userId, UserStatus requestedStatus)
            throws BusinessException, ServiceException {

        try {
            User administrator = requireAdministrator();
            AdministrativeStaff staff = requireStaff(userId);

            return updateStatus(staff, requestedStatus, administrator);

        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(
                    "No se pudo cambiar el estado del personal.",
                    exception);
        }
    }

    private int registerData(AdministrativeStaff staff, String token,
            User administrator)
            throws SQLException, DataAccessException, BusinessException {

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            IUserDAO userDAO = new UserDAO(transaction);

            IAdministrativeStaffDAO staffDAO =
                    new AdministrativeStaffDAO(transaction);

            IAccountTokenDAO tokenDAO =
                    new AccountTokenDAO(transaction);

            validateDuplicates(
                    staff.getUser(), staff.getPersonnelNumber(), userDAO);

            int userId = userDAO.create(staff.getUser());

            if (!InputValidation.isPositive(userId)) {
                throw new DataAccessException(
                        "No se obtuvo el identificador del usuario.", null);
            }

            AdministrativeStaff registeredStaff =
                    new AdministrativeStaff(
                            userId, staff.getPersonnelNumber());

            requireSuccess(staffDAO.create(registeredStaff));

            AccountToken accountToken = new AccountToken(
                    userId,
                    PasswordSecurity.hashToken(token),
                    TokenPurpose.ACTIVATION);

            requireSuccess(tokenDAO.create(accountToken));

            AuditLog audit = buildAudit(
                    administrator,
                    REGISTER_ACTION,
                    "Registro de personal administrativo.");

            saveAudit(transaction, audit, userId);

            transaction.commit();

            return userId;
        }
    }

    private void updateData(User editedUser, AdministrativeStaff stored,
            User administrator)
            throws SQLException, DataAccessException, BusinessException {

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            IUserDAO userDAO = new UserDAO(transaction);

            LoginCredentials credentials =
                    lockStaffAccount(stored, transaction);

            User user = credentials.getUser();

            copyNames(editedUser, user);

            requireSuccess(userDAO.update(user));

            AuditLog audit = buildAudit(
                    administrator,
                    UPDATE_ACTION,
                    "Actualización de datos personales.");

            saveAudit(transaction, audit, user.getId());

            transaction.commit();
        }
    }

    private UserStatus updateStatus(AdministrativeStaff staff,
            UserStatus requestedStatus, User administrator)
            throws SQLException, DataAccessException, BusinessException {

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            IUserDAO userDAO = new UserDAO(transaction);

            LoginCredentials credentials =
                    lockStaffAccount(staff, transaction);

            User user = credentials.getUser();

            UserStatus previousStatus = user.getStatus();

            UserStatus newStatus =
                    resolveStatus(credentials, requestedStatus);

            requireSuccess(
                    userDAO.updateStatus(user.getId(), newStatus));

            AuditLog audit = buildAudit(
                    administrator,
                    STATUS_ACTION,
                    "Estado: " + previousStatus + " a " + newStatus);

            saveAudit(transaction, audit, user.getId());

            transaction.commit();

            return newStatus;
        }
    }

    private LoginCredentials lockStaffAccount(
            AdministrativeStaff staff, DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {

        ILoginDAO loginDAO = new LoginDAO(transaction);

        Optional<LoginCredentials> credentials =
                loginDAO.findByEmail(
                        staff.getUser().getInstitutionalEmail());

        if (!credentials.isPresent()) {
            throw new BusinessException(
                    "La cuenta seleccionada no existe.");
        }

        User user = credentials.get().getUser();

        if (user.getId() != staff.getUserId()
                || user.getRole() != UserRole.PERSONAL_ADMINISTRATIVO) {

            throw new BusinessException(
                    "La cuenta no corresponde al personal administrativo.");
        }

        return credentials.get();
    }

    private User requireAdministrator()
            throws BusinessException, DataAccessException {

        User session = UserSessionManager.getCurrentUser();

        if (!InputValidation.isNotNull(session)
                || session.getRole() != UserRole.ADMINISTRADOR) {

            throw new BusinessException(
                    "No tienes permiso para gestionar personal administrativo.");
        }

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            IUserDAO userDAO = new UserDAO(transaction);

            Optional<User> administrator =
                    userDAO.findById(session.getId());

            if (!administrator.isPresent()
                    || !isActiveAdministrator(administrator.get())) {

                throw new BusinessException(
                        "No tienes permiso para gestionar personal administrativo.");
            }

            transaction.commit();

            return administrator.get();

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "No se pudo verificar al administrador.", exception);
        }
    }

    private boolean isActiveAdministrator(User user) {

        return user.getRole() == UserRole.ADMINISTRADOR
                && user.getStatus() == UserStatus.ACTIVO;
    }

    private User requireStaffData(AdministrativeStaff staff)
            throws BusinessException {

        if (!InputValidation.isNotNull(staff)
                || !InputValidation.isNotNull(staff.getUser())) {

            throw new BusinessException(
                    "Los datos del personal administrativo son obligatorios.");
        }

        return staff.getUser();
    }

    private AdministrativeStaff requireStaff(int userId)
            throws BusinessException, DataAccessException {

        if (!InputValidation.isPositive(userId)) {
            throw new BusinessException(
                    "Selecciona un registro de personal administrativo.");
        }

        Optional<AdministrativeStaff> staff =
                administrativeStaffDAO.findById(userId);

        if (!staff.isPresent()) {
            throw new BusinessException(
                    "El personal administrativo seleccionado no existe.");
        }

        return staff.get();
    }

    private void normalizeUserData(User user) {

        user.setFirstName(
                TextNormalizer.normalize(user.getFirstName()));

        user.setPaternalSurname(
                TextNormalizer.normalize(user.getPaternalSurname()));

        String maternalSurname =
                TextNormalizer.normalize(user.getMaternalSurname());

        if (maternalSurname.isEmpty()) {
            user.setMaternalSurname(null);
        } else {
            user.setMaternalSurname(maternalSurname);
        }
    }

    private void validateRegistration(AdministrativeStaff staff)
            throws BusinessException {

        StringJoiner errors = collectNameErrors(staff.getUser());

        if (!UserValidation.isValidInstitutionalEmail(
                staff.getUser().getInstitutionalEmail())) {

            errors.add("El correo institucional no es válido.");
        }

        if (!AdministrativeStaffValidation.isValidPersonnelNumber(
                staff.getPersonnelNumber())) {

            errors.add("El número de personal no es válido.");
        }

        rejectInvalidData(errors);
    }

    private void validateUserNames(User user)
            throws BusinessException {

        rejectInvalidData(collectNameErrors(user));
    }

    private StringJoiner collectNameErrors(User user) {

        StringJoiner errors = new StringJoiner("\n");

        if (!UserValidation.isValidFirstName(user.getFirstName())) {
            errors.add("El nombre ingresado no es válido.");
        }

        if (!UserValidation.isValidPaternalSurname(
                user.getPaternalSurname())) {

            errors.add("El apellido paterno no es válido.");
        }

        if (!UserValidation.isValidMaternalSurname(
                user.getMaternalSurname())) {

            errors.add("El apellido materno no es válido.");
        }

        return errors;
    }

    private void rejectInvalidData(StringJoiner errors)
            throws BusinessException {

        if (errors.length() > 0) {
            throw new BusinessException(errors.toString());
        }
    }

    private void validateDuplicates(User user, String personnelNumber,
            IUserDAO userDAO)
            throws BusinessException, DataAccessException {

        if (userDAO.existsByEmail(user.getInstitutionalEmail()) == EXISTS
                || administrativeStaffDAO.existsByPersonnelNumber(
                        personnelNumber)) {

            throw new BusinessException(
                    "Registro duplicado, revisa la información.");
        }
    }

    private void prepareUserForRegistration(User user) {

        user.setRole(UserRole.PERSONAL_ADMINISTRATIVO);
        user.setStatus(UserStatus.PENDIENTE);
    }

    private void validateImmutableFields(AdministrativeStaff edited,
            AdministrativeStaff stored) throws BusinessException {

        if (!Objects.equals(edited.getPersonnelNumber(),
                stored.getPersonnelNumber())
                || !Objects.equals(
                        edited.getUser().getInstitutionalEmail(),
                        stored.getUser().getInstitutionalEmail())) {

            throw new BusinessException(
                    "Los identificadores institucionales no se pueden modificar.");
        }
    }

    private void copyNames(User source, User target) {

        target.setFirstName(source.getFirstName());
        target.setPaternalSurname(source.getPaternalSurname());
        target.setMaternalSurname(source.getMaternalSurname());
    }

    private UserStatus resolveStatus(LoginCredentials credentials,
            UserStatus requestedStatus) throws BusinessException {

        UserStatus currentStatus = credentials.getUser().getStatus();

        if (currentStatus == UserStatus.BLOQUEADO) {
            throw new BusinessException(
                    "El bloqueo temporal no se gestiona desde esta opción.");
        }

        if (requestedStatus == UserStatus.INACTIVO
                && currentStatus != UserStatus.INACTIVO) {

            return UserStatus.INACTIVO;
        }

        if (requestedStatus == UserStatus.ACTIVO
                && currentStatus == UserStatus.INACTIVO) {

            if (credentials.getPasswordHash() != null) {
                return UserStatus.ACTIVO;
            }

            return UserStatus.PENDIENTE;
        }

        throw new BusinessException(
                "El cambio de estado solicitado no es válido.");
    }

    private AuditLog buildAudit(User administrator, String action,
            String detail) {

        String actorName = TextNormalizer.normalize(
                administrator.getFirstName() + " "
                + administrator.getPaternalSurname() + " "
                + TextNormalizer.normalize(
                        administrator.getMaternalSurname()));

        AuditLog audit = new AuditLog(
                administrator.getId(),
                actorName,
                administrator.getRole());

        audit.setAction(action);
        audit.setEntity(AUDIT_ENTITY);
        audit.setDetail(detail);

        return audit;
    }

    private void saveAudit(DatabaseTransaction transaction,
            AuditLog audit, int recordId) throws DataAccessException {

        IAuditLogDAO auditLogDAO = new AuditLogDAO(transaction);

        audit.setRecordId(recordId);

        requireSuccess(auditLogDAO.create(audit));
    }

    private void requireSuccess(int result)
            throws DataAccessException {

        if (result != SUCCESS) {
            throw new DataAccessException(
                    "No se pudo completar la operación de persistencia.",
                    null);
        }
    }
}