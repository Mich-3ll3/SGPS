package mx.uv.sgps.model.dao;

import static com.sun.xml.internal.ws.spi.db.BindingContextFactory.LOGGER;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.interfaces.ILoginDAO;

public class LoginDAO implements ILoginDAO {
    
    private static final String SELECT_USER_QUERY =
            "SELECT id, correo_institucional, contrasena, nombre, "
            + "apellido_paterno, apellido_materno, rol, estado, "
            + "intentos_fallidos, bloqueado_hasta, fecha_registro "
            + "FROM USUARIO WHERE correo_institucional = ? FOR UPDATE";
    
    private static final String UPDATE_LOGIN_STATE_QUERY =
            "UPDATE USUARIO SET estado = ?, intentos_fallidos = ?, "
            + "bloqueado_hasta = ? WHERE id = ?";
    
    private final Connection connection;

    public LoginDAO(DatabaseTransaction transaction) {
        connection = transaction.getConnection();
    }

    @Override
    public Optional<LoginCredentials> findByEmail(String email)
            throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_USER_QUERY)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(new LoginCredentials(
                            UserDAO.buildUser(resultSet),
                            resultSet.getString("contrasena")));
                }

                return Optional.empty();
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar credenciales.", exception);
        }
    }

    @Override
    public int updateLoginState(User user) throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                UPDATE_LOGIN_STATE_QUERY)) {

            statement.setString(1, user.getStatus().name());
            statement.setInt(2, user.getFailedAttempts());

            if (user.getBlockedUntil() == null) {
                statement.setNull(3, Types.TIMESTAMP);
            } else {
                statement.setTimestamp(3,
                        Timestamp.valueOf(user.getBlockedUntil()));
            }

            statement.setInt(4, user.getId());

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al actualizar el acceso.", exception);
        }
    }
}
