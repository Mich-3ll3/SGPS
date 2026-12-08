package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

import mx.uv.sgps.model.dao.LoginDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.AuthenticationValidation;
import mx.uv.sgps.model.validation.UserValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.ILoginDAO;
import mx.uv.sgps.utils.PasswordSecurity;
import mx.uv.sgps.utils.TextNormalizer;

public class LoginManager {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private static final int SUCCESS = 1;
    private static final int NO_FAILED_ATTEMPTS = 0;

    public User login(String email, String password) throws BusinessException, ServiceException {

        String normalizedEmail = TextNormalizer.normalize(email);

        validateLoginData(normalizedEmail, password);

        Optional<User> authenticatedUser;

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            ILoginDAO loginDAO = new LoginDAO(transaction);

            authenticatedUser = authenticate(normalizedEmail, password, loginDAO);

            transaction.commit();

        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(
                    "No se pudo completar el inicio de sesión.", exception);
        }

        if (!authenticatedUser.isPresent()) {
            throw new BusinessException(    "Correo o contraseña incorrectos.");
        }

        return authenticatedUser.get();
    }

    private void validateLoginData(String email, String password) throws BusinessException {

        if (!UserValidation.isValidInstitutionalEmail(email)) {
            throw new BusinessException("Ingresa un correo institucional válido.");
        }

        if (!AuthenticationValidation.isValidLoginPassword(password)) {
            throw new BusinessException("Ingresa una contraseña válida.");
        }
    }

    private Optional<User> authenticate(String email, String password, ILoginDAO loginDAO) 
            throws BusinessException, DataAccessException, ServiceException {

        Optional<LoginCredentials> optional = loginDAO.findByEmail(email);

        if (!optional.isPresent()) {
            return Optional.empty();
        }

        LoginCredentials credentials = optional.get();
        User user = credentials.getUser();

        validateState(user, credentials.getPasswordHash());

        if (user.getStatus() == UserStatus.BLOQUEADO) {
            resetState(user);
            saveState(user, loginDAO);
        }

        if (!verifyPassword(password, credentials.getPasswordHash())) {
            registerFailure(user, loginDAO);
            return Optional.empty();
        }

        if (user.getFailedAttempts() != NO_FAILED_ATTEMPTS || user.getBlockedUntil() != null) {

            resetState(user);
            saveState(user, loginDAO);
        }

        return Optional.of(user);
    }

    private void validateState(User user, String hash) throws BusinessException {

        if (user.getStatus() == UserStatus.INACTIVO) {
            throw new BusinessException(
                    "La cuenta está inactiva.");
        }

        if (user.getStatus() == UserStatus.PENDIENTE || hash == null) {
            throw new BusinessException(
                    "La cuenta aún no ha sido activada.");
        }

        if (user.getStatus() == UserStatus.BLOQUEADO
                && (user.getBlockedUntil() == null
                || LocalDateTime.now().isBefore(user.getBlockedUntil()))) {

            throw new BusinessException(
                    "La cuenta está bloqueada temporalmente. Intenta más tarde.");
        }
    }

    private boolean verifyPassword(String password, String passwordHash) throws ServiceException {

        try {
            return PasswordSecurity.verifyPassword(password, passwordHash);
        } catch (IllegalStateException exception) {
            throw new ServiceException(
                    "No se pudo verificar la contraseña.", exception);
        }
    }

    private void registerFailure(User user, ILoginDAO loginDAO) throws DataAccessException {

        user.setFailedAttempts(user.getFailedAttempts() + 1);

        if (user.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
            user.setStatus(UserStatus.BLOQUEADO);
            user.setBlockedUntil(
                    LocalDateTime.now().plusMinutes(LOCK_MINUTES));
        }

        saveState(user, loginDAO);
    }

    private void resetState(User user) {
        user.setStatus(UserStatus.ACTIVO);
        user.setFailedAttempts(NO_FAILED_ATTEMPTS);
        user.setBlockedUntil(null);
    }

    private void saveState(User user, ILoginDAO loginDAO) throws DataAccessException {

        if (loginDAO.updateLoginState(user) != SUCCESS) {
            throw new DataAccessException(
                    "No se pudo actualizar el estado de acceso.", null);
        }
    }
}