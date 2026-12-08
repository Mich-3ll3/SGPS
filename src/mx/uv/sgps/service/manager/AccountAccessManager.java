package mx.uv.sgps.service.manager;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

import javax.mail.MessagingException;

import mx.uv.sgps.model.dao.AccountTokenDAO;
import mx.uv.sgps.model.dao.LoginDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.AuthenticationValidation;
import mx.uv.sgps.model.validation.InputValidation;
import mx.uv.sgps.model.validation.UserValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAccountTokenDAO;
import mx.uv.sgps.service.interfaces.ILoginDAO;
import mx.uv.sgps.utils.EmailService;
import mx.uv.sgps.utils.PasswordSecurity;
import mx.uv.sgps.utils.TextNormalizer;

public class AccountAccessManager {

    private static final int SUCCESS = 1;

    private final EmailService emailService = new EmailService();

    public void requestToken(String email, TokenPurpose purpose) 
            throws BusinessException, ServiceException {

        String normalizedEmail = TextNormalizer.normalize(email);

        validateRequest(normalizedEmail, purpose);

        Optional<String> token;

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            token = issueToken(normalizedEmail, purpose, transaction);
            transaction.commit();

        } catch (SQLException | DataAccessException| IllegalStateException exception) {

            throw new ServiceException("No se pudo generar el token.", exception);
        }

        if (token.isPresent()) {
            sendTokenEmail(normalizedEmail, token.get(), purpose);
        }
    }

    public void changePassword(PasswordChange request, String confirmation, TokenPurpose purpose)
            throws BusinessException, ServiceException {

        validatePasswordChange(request, confirmation, purpose);

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            applyPassword(request, purpose, transaction);
            transaction.commit();

        } catch (SQLException | DataAccessException| IllegalStateException exception) {

            throw new ServiceException(
                    "No se pudo actualizar la contraseña.", exception);
        }
    }

    void sendActivationEmail(String email, String token) throws ServiceException {

        sendTokenEmail(email, token, TokenPurpose.ACTIVATION);
    }

    void retryActivationEmail(User user) throws BusinessException, ServiceException {

        if (!InputValidation.isNotNull(user)) {
            throw new BusinessException("El usuario no es válido.");
        }

        String plainToken;

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {

            plainToken = renewActivationToken(user, transaction);
            transaction.commit();

        } catch (SQLException | DataAccessException| IllegalStateException exception) {

            throw new ServiceException(
                    "No se pudo renovar el token de activación.", exception);
        }

        sendActivationEmail(user.getInstitutionalEmail(), plainToken);
    }

    private Optional<String> issueToken(String email, TokenPurpose purpose,
            DatabaseTransaction transaction) throws DataAccessException {

        ILoginDAO loginDAO = new LoginDAO(transaction);
        IAccountTokenDAO tokenDAO = new AccountTokenDAO(transaction);

        Optional<LoginCredentials> optional = loginDAO.findByEmail(email);

        if (!optional.isPresent() || !isEligible(optional.get(), purpose)) {
            return Optional.empty();
        }

        String plainToken = PasswordSecurity.generateToken();

        AccountToken token = new AccountToken(
                optional.get().getUser().getId(),
                PasswordSecurity.hashToken(plainToken),
                purpose);

        if (tokenDAO.hasRecentToken(token)) {
            return Optional.empty();
        }

        replaceToken(token, tokenDAO);

        return Optional.of(plainToken);
    }

    private String renewActivationToken(User user, DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {

        ILoginDAO loginDAO = new LoginDAO(transaction);
        IAccountTokenDAO tokenDAO = new AccountTokenDAO(transaction);

        Optional<LoginCredentials> optional =
                loginDAO.findByEmail(user.getInstitutionalEmail());

        if (!optional.isPresent()
                || optional.get().getUser().getId() != user.getId()
                || !isEligible(optional.get(), TokenPurpose.ACTIVATION)) {

            throw new BusinessException(
                    "La cuenta no está pendiente de activación.");
        }

        String plainToken = PasswordSecurity.generateToken();

        AccountToken token = new AccountToken(
                user.getId(),
                PasswordSecurity.hashToken(plainToken),
                TokenPurpose.ACTIVATION);

        replaceToken(token, tokenDAO);

        return plainToken;
    }

    private void replaceToken(AccountToken token, IAccountTokenDAO tokenDAO) 
            throws DataAccessException {

        tokenDAO.invalidate(token);

        requireSuccess(tokenDAO.create(token));
    }

    private void applyPassword(PasswordChange request, TokenPurpose purpose,
            DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {

        ILoginDAO loginDAO = new LoginDAO(transaction);
        IAccountTokenDAO tokenDAO = new AccountTokenDAO(transaction);

        Optional<LoginCredentials> optional = loginDAO.findByEmail(request.getEmail());

        if (!optional.isPresent() || !isEligible(optional.get(), purpose)) {
            throw new BusinessException(
                    "No se puede procesar el token de esta cuenta.");
        }

        AccountToken token = new AccountToken(
                optional.get().getUser().getId(),
                PasswordSecurity.hashToken(request.getToken()),
                purpose);

        if (tokenDAO.consume(token) != SUCCESS) {
            throw new BusinessException(
                    "El token es inválido, expiró o ya fue utilizado.");
        }

        String passwordHash = PasswordSecurity.hashPassword(request.getPassword());

        requireSuccess(tokenDAO.savePassword(token, passwordHash));

        tokenDAO.invalidate(token);
    }

    private boolean isEligible(LoginCredentials credentials, TokenPurpose purpose) {

        User user = credentials.getUser();

        if (purpose == TokenPurpose.ACTIVATION) {
            return user.getStatus() == UserStatus.PENDIENTE;
        }

        return credentials.getPasswordHash() != null
                && (user.getStatus() == UserStatus.ACTIVO
                || user.getStatus() == UserStatus.BLOQUEADO);
    }

    private void validateRequest(String email, TokenPurpose purpose)
            throws BusinessException {

        if (!UserValidation.isValidInstitutionalEmail(email)) {
            throw new BusinessException(
                    "Ingresa un correo institucional válido.");
        }

        if (!InputValidation.isNotNull(purpose)) {
            throw new BusinessException(
                    "El propósito del token no es válido.");
        }
    }

    private void validatePasswordChange(PasswordChange request,
            String confirmation, TokenPurpose purpose)
            throws BusinessException {

        if (!InputValidation.isNotNull(request)) {
            throw new BusinessException(
                    "Los datos de la solicitud no son válidos.");
        }

        validateRequest(request.getEmail(), purpose);

        if (!AuthenticationValidation.isValidToken(request.getToken())) {
            throw new BusinessException("El token no es válido.");
        }

        if (!AuthenticationValidation.isValidNewPassword(
                request.getPassword())) {

            throw new BusinessException(
                    "Usa entre 8 y 64 caracteres, una mayúscula, "
                    + "un número y un símbolo (@#$%^&+=!).");
        }

        if (!AuthenticationValidation.passwordsMatch(
                request.getPassword(), confirmation)) {

            throw new BusinessException(
                    "Las contraseñas no coinciden.");
        }
    }

    private void sendTokenEmail(String email, String token,
            TokenPurpose purpose) throws ServiceException {

        try {
            emailService.sendToken(email, token, purpose);

        } catch (MessagingException | IOException exception) {
            throw new ServiceException(
                    "El token fue registrado, pero no fue posible "
                    + "enviar el correo.", exception);
        }
    }

    private void requireSuccess(int result) throws DataAccessException {

        if (result != SUCCESS) {
            throw new DataAccessException(
                    "No se pudo completar la operación de cuenta.", null);
        }
    }

    public static final class PasswordChange {

        private final String email;
        private final String token;
        private final String password;

        public PasswordChange(String email, String token, String password) {
            this.email = TextNormalizer.normalize(email);
            this.token = TextNormalizer.normalize(token);
            this.password = password;
        }

        public String getEmail() {
            return email;
        }

        public String getToken() {
            return token;
        }

        public String getPassword() {
            return password;
        }
    }
}
