package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.service.interfaces.IAccountTokenDAO;

public class AccountTokenDAO implements IAccountTokenDAO {

    private static final int ACTIVATION_HOURS = 24;
    private static final int RECOVERY_HOURS = 1;

    private static final String ACTIVATION_TABLE = "TOKEN_ACTIVACION";
    private static final String RECOVERY_TABLE = "TOKEN_RECUPERACION";

    private static final String INSERT_QUERY = "INSERT INTO %s "
            + "(usuario_id, token_hash, fecha_expiracion) "
            + "VALUES (?, ?, TIMESTAMPADD(HOUR, ?, CURRENT_TIMESTAMP))";

    private static final String CONSUME_QUERY = "UPDATE %s SET usado = TRUE, "
            + "fecha_uso = CURRENT_TIMESTAMP WHERE usuario_id = ? "
            + "AND BINARY token_hash = BINARY ? "
            + "AND usado = FALSE AND fecha_expiracion > CURRENT_TIMESTAMP";

    private static final String INVALIDATE_QUERY = "UPDATE %s SET usado = TRUE, "
            + "fecha_uso = CURRENT_TIMESTAMP "
            + "WHERE usuario_id = ? AND usado = FALSE";

    private static final String RECENT_QUERY = "SELECT id FROM %s "
            + "WHERE usuario_id = ? "
            + "AND fecha_creacion > TIMESTAMPADD(MINUTE, -1, CURRENT_TIMESTAMP) "
            + "LIMIT 1";

    private static final String ACTIVATE_QUERY = "UPDATE USUARIO SET contrasena = ?, "
            + "estado = 'ACTIVO', intentos_fallidos = 0, bloqueado_hasta = NULL "
            + "WHERE id = ? AND estado = 'PENDIENTE'";

    private static final String RECOVER_QUERY = "UPDATE USUARIO SET contrasena = ?, "
            + "estado = 'ACTIVO', intentos_fallidos = 0, bloqueado_hasta = NULL "
            + "WHERE id = ? AND estado IN ('ACTIVO', 'BLOQUEADO')";

    private final Connection connection;

    public AccountTokenDAO(DatabaseTransaction transaction) {
        connection = transaction.getConnection();
    }

    @Override
    public int create(AccountToken token) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                String.format(INSERT_QUERY, getTable(token)))) {

            statement.setInt(1, token.getUserId());
            statement.setString(2, token.getTokenHash());
            statement.setInt(3, getExpirationHours(token));

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public int consume(AccountToken token) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                String.format(CONSUME_QUERY, getTable(token)))) {

            statement.setInt(1, token.getUserId());
            statement.setString(2, token.getTokenHash());

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public int invalidate(AccountToken token) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                String.format(INVALIDATE_QUERY, getTable(token)))) {

            statement.setInt(1, token.getUserId());

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public boolean hasRecentToken(AccountToken token)
            throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                String.format(RECENT_QUERY, getTable(token)))) {

            statement.setInt(1, token.getUserId());

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }

        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    @Override
    public int savePassword(AccountToken token, String passwordHash)
            throws DataAccessException {

        String query = getPasswordQuery(token);

        try (PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, passwordHash);
            statement.setInt(2, token.getUserId());

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw databaseError(exception);
        }
    }

    private String getTable(AccountToken token) {
        if (token.getPurpose() == TokenPurpose.ACTIVATION) {
            return ACTIVATION_TABLE;
        }

        return RECOVERY_TABLE;
    }

    private int getExpirationHours(AccountToken token) {
        if (token.getPurpose() == TokenPurpose.ACTIVATION) {
            return ACTIVATION_HOURS;
        }

        return RECOVERY_HOURS;
    }

    private String getPasswordQuery(AccountToken token) {
        if (token.getPurpose() == TokenPurpose.ACTIVATION) {
            return ACTIVATE_QUERY;
        }

        return RECOVER_QUERY;
    }

    private DataAccessException databaseError(SQLException exception) {
        return new DataAccessException(
                "Error al procesar el token o contraseña.", exception);
    }
}