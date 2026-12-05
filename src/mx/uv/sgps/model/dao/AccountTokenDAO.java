package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.service.interfaces.IAccountTokenDAO;

public class AccountTokenDAO implements IAccountTokenDAO {
    private static final Logger LOGGER = Logger.getLogger(AccountTokenDAO.class.getName());
    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;
    private static final String INSERT_QUERY = "INSERT INTO %s "
            + "(usuario_id, token_hash, fecha_expiracion) "
            + "VALUES (?, ?, TIMESTAMPADD(HOUR, ?, CURRENT_TIMESTAMP))";
    private static final String CONSUME_QUERY = "UPDATE %s SET usado = TRUE, "
            + "fecha_uso = CURRENT_TIMESTAMP WHERE usuario_id = ? AND BINARY token_hash = BINARY ? "
            + "AND usado = FALSE AND fecha_expiracion > CURRENT_TIMESTAMP";
    private static final String INVALIDATE_QUERY = "UPDATE %s SET usado = TRUE, "
            + "fecha_uso = CURRENT_TIMESTAMP WHERE usuario_id = ? AND usado = FALSE";
    private static final String RECENT_QUERY = "SELECT id FROM %s WHERE usuario_id = ? "
            + "AND fecha_creacion > TIMESTAMPADD(MINUTE, -1, CURRENT_TIMESTAMP) LIMIT 1";
    private static final String ACTIVATE_QUERY = "UPDATE USUARIO SET contrasena = ?, "
            + "estado = 'ACTIVO', intentos_fallidos = 0, bloqueado_hasta = NULL "
            + "WHERE id = ? AND estado = 'PENDIENTE'";
    private static final String RECOVER_QUERY = "UPDATE USUARIO SET contrasena = ?, "
            + "estado = 'ACTIVO', intentos_fallidos = 0, bloqueado_hasta = NULL "
            + "WHERE id = ? AND estado IN ('ACTIVO', 'BLOQUEADO')";

    @Override
    public int create(AccountToken token, Connection connection) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                String.format(INSERT_QUERY, table(token)))) {
            statement.setInt(1, token.getUserId());
            statement.setString(2, token.getTokenHash());
            statement.setInt(3, token.getPurpose() == TokenPurpose.ACTIVATION ? 24 : 1);
            return result(statement);
        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public int consume(AccountToken token, Connection connection) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                String.format(CONSUME_QUERY, table(token)))) {
            statement.setInt(1, token.getUserId());
            statement.setString(2, token.getTokenHash());
            return result(statement);
        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public int invalidate(AccountToken token, Connection connection) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                String.format(INVALIDATE_QUERY, table(token)))) {
            statement.setInt(1, token.getUserId());
            return result(statement);
        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public boolean hasRecentToken(AccountToken token, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                String.format(RECENT_QUERY, table(token)))) {
            statement.setInt(1, token.getUserId());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public int savePassword(AccountToken token, String passwordHash, Connection connection)
            throws DataAccessException {
        String query = token.getPurpose() == TokenPurpose.ACTIVATION
                ? ACTIVATE_QUERY : RECOVER_QUERY;
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, passwordHash);
            statement.setInt(2, token.getUserId());
            return result(statement);
        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    private String table(AccountToken token) {
        return token.getPurpose() == TokenPurpose.ACTIVATION
                ? "TOKEN_ACTIVACION" : "TOKEN_RECUPERACION";
    }

    private int result(PreparedStatement statement) throws SQLException {
        return statement.executeUpdate() > 0 ? SUCCESS : FAILURE;
    }

    private DataAccessException databaseError(SQLException exception) {
        LOGGER.log(Level.SEVERE, "Error de persistencia de cuentas. SQLState: {0}",
                exception.getSQLState());
        return new DataAccessException("Error al procesar el token o contraseña.", exception);
    }
}
