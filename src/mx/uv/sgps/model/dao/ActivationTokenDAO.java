package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.ActivationToken;
import mx.uv.sgps.service.interfaces.IActivationTokenDAO;

/**
 *
 * @author m1ch3
 */

public class ActivationTokenDAO implements IActivationTokenDAO {

    private static final Logger LOGGER =
            Logger.getLogger(ActivationTokenDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_ACTIVATION_TOKEN_QUERY =
            "INSERT INTO TOKEN_ACTIVACION "
            + "(usuario_id, token_hash, fecha_expiracion) "
            + "VALUES (?, ?, ?)";

    private static final String SELECT_ACTIVATION_TOKEN_BY_HASH_QUERY =
            "SELECT id, usuario_id, token_hash, fecha_expiracion, "
            + "usado, fecha_uso, fecha_creacion "
            + "FROM TOKEN_ACTIVACION WHERE token_hash = ?";

    private static final String MARK_ACTIVATION_TOKEN_AS_USED_QUERY =
            "UPDATE TOKEN_ACTIVACION "
            + "SET usado = TRUE, fecha_uso = CURRENT_TIMESTAMP "
            + "WHERE id = ? AND usado = FALSE "
            + "AND fecha_expiracion > CURRENT_TIMESTAMP";

    private static final String INVALIDATE_USER_TOKENS_QUERY =
            "UPDATE TOKEN_ACTIVACION "
            + "SET usado = TRUE, fecha_uso = CURRENT_TIMESTAMP "
            + "WHERE usuario_id = ? AND usado = FALSE";

    @Override
    public int create(ActivationToken activationToken) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            
            return create(activationToken, connection);
            
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar el token de activación.",
                    exception);

            throw new DataAccessException(
                    "Error al registrar el token de activación.", exception);
        }
    }

    public int create(ActivationToken activationToken, Connection connection) 
            throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_ACTIVATION_TOKEN_QUERY)) {

            statement.setInt(1, activationToken.getUserId());
            statement.setString(2, activationToken.getTokenHash());
            statement.setTimestamp(3,
                    Timestamp.valueOf(activationToken.getExpirationDate()));

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar el token de activación.", exception);

            throw new DataAccessException(
                    "Error al registrar el token de activación.", exception);
        }

        return result;
    }

    @Override
    public Optional<ActivationToken> findByTokenHash(String tokenHash) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            
            return findByTokenHash(tokenHash, connection);
            
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al consultar el token de activación.",
                    exception);

            throw new DataAccessException(
                    "Error al consultar el token de activación.", exception);
        }
    }

    public Optional<ActivationToken> findByTokenHash(String tokenHash, Connection connection)
            throws DataAccessException {

        Optional<ActivationToken> optionalToken = Optional.empty();

        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_ACTIVATION_TOKEN_BY_HASH_QUERY)) {

            statement.setString(1, tokenHash);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalToken = buildOptionalActivationToken(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar el token de activación.", exception);

            throw new DataAccessException(
                    "Error al consultar el token de activación.", exception);
        }

        return optionalToken;
    }

    @Override
    public int markAsUsed(int tokenId) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            return markAsUsed(tokenId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar el token de activación.",
                    exception);

            throw new DataAccessException(
                    "Error al marcar el token como utilizado.", exception);
        }
    }

    public int markAsUsed(int tokenId, Connection connection) throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                MARK_ACTIVATION_TOKEN_AS_USED_QUERY)) {

            statement.setInt(1, tokenId);

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al marcar el token como utilizado.", exception);

            throw new DataAccessException(
                    "Error al marcar el token como utilizado.", exception);
        }

        return result;
    }

    @Override
    public int invalidateTokensByUserId(int userId) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            
            return invalidateTokensByUserId(userId, connection);
            
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al invalidar los tokens.", exception);

            throw new DataAccessException(
                    "Error al invalidar los tokens de activación.", exception);
        }
    }

    public int invalidateTokensByUserId(int userId, Connection connection) 
            throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INVALIDATE_USER_TOKENS_QUERY)) {

            statement.setInt(1, userId);

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al invalidar los tokens de activación.", exception);

            throw new DataAccessException(
                    "Error al invalidar los tokens de activación.", exception);
        }

        return result;
    }

    private Optional<ActivationToken> buildOptionalActivationToken( ResultSet resultSet) 
            throws SQLException {

        Optional<ActivationToken> optionalToken = Optional.empty();

        if (resultSet.next()) {
            optionalToken = Optional.of(buildActivationToken(resultSet));
        }

        return optionalToken;
    }

    private ActivationToken buildActivationToken(ResultSet resultSet) throws SQLException {

        ActivationToken activationToken = new ActivationToken();

        activationToken.setId(resultSet.getInt("id"));
        activationToken.setUserId(resultSet.getInt("usuario_id"));
        activationToken.setTokenHash(resultSet.getString("token_hash"));
        activationToken.setUsed(resultSet.getBoolean("usado"));

        Timestamp expirationDate = resultSet.getTimestamp("fecha_expiracion");
        Timestamp usageDate = resultSet.getTimestamp("fecha_uso");
        Timestamp creationDate = resultSet.getTimestamp("fecha_creacion");

        if (expirationDate != null) {
            activationToken.setExpirationDate(expirationDate.toLocalDateTime());
        }

        if (usageDate != null) {
            activationToken.setUsageDate(usageDate.toLocalDateTime());
        }

        if (creationDate != null) {
            activationToken.setCreationDate(creationDate.toLocalDateTime());
        }

        return activationToken;
    }
    
}
