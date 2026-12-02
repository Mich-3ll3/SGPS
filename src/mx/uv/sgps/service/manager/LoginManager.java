package mx.uv.sgps.service.manager;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.Optional;
import mx.uv.sgps.model.dao.LoginDAO;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.AuthenticationValidator;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.interfaces.ILoginDAO;
import mx.uv.sgps.utils.PasswordSecurity;

public class LoginManager {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private final ILoginDAO loginDAO;

    public LoginManager() {
        this(new LoginDAO());
    }

    public LoginManager(ILoginDAO loginDAO) {
        this.loginDAO = loginDAO;
    }

    public User login(String email, String password) throws BusinessException, DataAccessException {
        String normalizedEmail = email == null ? "" : email.trim();
        AuthenticationValidator.validateEmail(normalizedEmail);
        AuthenticationValidator.validateLoginPassword(password);
        User user = AuthTransaction.execute(connection ->
                authenticate(normalizedEmail, password, connection));
        // Commit failed attempts before reporting incorrect credentials.
        if (user == null) {
            throw new BusinessException("Correo o contraseña incorrectos.");
        }
        return user;
    }

    private User authenticate(String email, String password, Connection connection)
            throws BusinessException, DataAccessException {
        Optional<LoginCredentials> optional = loginDAO.findByEmail(email, connection);
        if (!optional.isPresent()) {
            return null;
        }
        LoginCredentials credentials = optional.get();
        User user = credentials.getUser();
        validateState(user, credentials.getPasswordHash());
        if (user.getStatus() == UserStatus.BLOQUEADO) {
            resetState(user);
            saveState(user, connection);
        }
        if (!PasswordSecurity.verifyPassword(password, credentials.getPasswordHash())) {
            registerFailure(user, connection);
            return null;
        }
        if (user.getFailedAttempts() != 0 || user.getBlockedUntil() != null) {
            resetState(user);
            saveState(user, connection);
        }
        return user;
    }

    private void validateState(User user, String hash) throws BusinessException {
        if (user.getStatus() == UserStatus.INACTIVO) {
            throw new BusinessException("La cuenta está inactiva.");
        }
        if (user.getStatus() == UserStatus.PENDIENTE || hash == null) {
            throw new BusinessException("La cuenta aún no ha sido activada.");
        }
        if (user.getStatus() == UserStatus.BLOQUEADO && (user.getBlockedUntil() == null
                || LocalDateTime.now().isBefore(user.getBlockedUntil()))) {
            throw new BusinessException("La cuenta está bloqueada temporalmente. Intenta más tarde.");
        }
    }

    private void registerFailure(User user, Connection connection) throws DataAccessException {
        user.setFailedAttempts(user.getFailedAttempts() + 1);
        if (user.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
            user.setStatus(UserStatus.BLOQUEADO);
            user.setBlockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
        }
        saveState(user, connection);
    }

    private void resetState(User user) {
        user.setStatus(UserStatus.ACTIVO);
        user.setFailedAttempts(0);
        user.setBlockedUntil(null);
    }

    private void saveState(User user, Connection connection) throws DataAccessException {
        if (loginDAO.updateLoginState(user, connection) != 1) {
            throw new DataAccessException("No se pudo actualizar el estado de acceso.", null);
        }
    }
}
