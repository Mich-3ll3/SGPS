package mx.uv.sgps.service.manager;

import java.sql.Connection;
import java.util.Optional;
import mx.uv.sgps.model.dao.AccountTokenDAO;
import mx.uv.sgps.model.dao.LoginDAO;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.AuthenticationValidator;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.interfaces.IAccountTokenDAO;
import mx.uv.sgps.service.interfaces.ILoginDAO;
import mx.uv.sgps.utils.EmailService;
import mx.uv.sgps.utils.PasswordSecurity;

public class AccountAccessManager {
    private final ILoginDAO loginDAO = new LoginDAO();
    private final IAccountTokenDAO tokenDAO = new AccountTokenDAO();
    private final EmailService emailService = new EmailService();

    public void requestToken(String email, TokenPurpose purpose)
            throws BusinessException, DataAccessException {
        String normalized = email == null ? "" : email.trim();
        AuthenticationValidator.validateEmail(normalized);
        String token = AuthTransaction.execute(connection -> issueToken(normalized, purpose, connection));
        if (token != null) {
            emailService.sendToken(normalized, token, purpose);
        }
    }

    private String issueToken(String email, TokenPurpose purpose, Connection connection)
            throws DataAccessException {
        Optional<LoginCredentials> optional = loginDAO.findByEmail(email, connection);
        if (!optional.isPresent() || !eligible(optional.get(), purpose)) {
            return null;
        }
        String plainToken = PasswordSecurity.generateToken();
        AccountToken token = new AccountToken(optional.get().getUser().getId(),
                PasswordSecurity.hashToken(plainToken), purpose);
        if (tokenDAO.hasRecentToken(token, connection)) {
            return null;
        }
        tokenDAO.invalidate(token, connection);
        requireSuccess(tokenDAO.create(token, connection));
        return plainToken;
    }

    public void changePassword(PasswordChange request, String confirmation, TokenPurpose purpose)
            throws BusinessException, DataAccessException {
        AuthenticationValidator.validateEmail(request.getEmail());
        AuthenticationValidator.validateToken(request.getToken());
        AuthenticationValidator.validateNewPassword(request.getPassword(), confirmation);
        AuthTransaction.execute(connection -> {
            applyPassword(request, purpose, connection);
            return null;
        });
    }

    private void applyPassword(PasswordChange request, TokenPurpose purpose,
            Connection connection) throws BusinessException, DataAccessException {
        Optional<LoginCredentials> optional = loginDAO.findByEmail(request.getEmail(), connection);
        if (!optional.isPresent() || !eligible(optional.get(), purpose)) {
            throw new BusinessException("No se puede procesar el token de esta cuenta.");
        }
        AccountToken token = new AccountToken(optional.get().getUser().getId(),
                PasswordSecurity.hashToken(request.getToken()), purpose);
        if (tokenDAO.consume(token, connection) != 1) {
            throw new BusinessException("El token es inválido, expiró o ya fue utilizado.");
        }
        String hash = PasswordSecurity.hashPassword(request.getPassword());
        requireSuccess(tokenDAO.savePassword(token, hash, connection));
        tokenDAO.invalidate(token, connection);
    }

    private boolean eligible(LoginCredentials credentials, TokenPurpose purpose) {
        User user = credentials.getUser();
        if (purpose == TokenPurpose.ACTIVATION) {
            return user.getStatus() == UserStatus.PENDIENTE;
        }
        return credentials.getPasswordHash() != null
                && (user.getStatus() == UserStatus.ACTIVO || user.getStatus() == UserStatus.BLOQUEADO);
    }

    private void requireSuccess(int result) throws DataAccessException {
        if (result != 1) {
            throw new DataAccessException("No se pudo completar la operación de cuenta.", null);
        }
    }

    // Used by registration managers inside their existing transaction.
    public String createActivationToken(int userId, Connection connection) throws DataAccessException {
        String token = PasswordSecurity.generateToken();
        AccountToken accountToken = new AccountToken(userId, PasswordSecurity.hashToken(token),
                TokenPurpose.ACTIVATION);
        requireSuccess(tokenDAO.create(accountToken, connection));
        return token;
    }

    public void sendActivationEmail(String email, String token) throws DataAccessException {
        emailService.sendToken(email, token, TokenPurpose.ACTIVATION);
    }

    public static final class PasswordChange {
        private final String email;
        private final String token;
        private final String password;

        public PasswordChange(String email, String token, String password) {
            this.email = email == null ? "" : email.trim();
            this.token = token == null ? "" : token.trim();
            this.password = password;
        }
        public String getEmail() { return email; }
        public String getToken() { return token; }
        public String getPassword() { return password; }
    }
}
