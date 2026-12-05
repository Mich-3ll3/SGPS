package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.service.interfaces.ILoginDAO;

public class LoginDAO implements ILoginDAO {
    private static final Logger LOGGER = Logger.getLogger(LoginDAO.class.getName());
    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;
    private static final String SELECT_USER_QUERY =
            "SELECT id, correo_institucional, contrasena, nombre, "
            + "apellido_paterno, apellido_materno, rol, estado, "
            + "intentos_fallidos, bloqueado_hasta, fecha_registro "
            + "FROM USUARIO WHERE correo_institucional = ? FOR UPDATE";
    private static final String UPDATE_LOGIN_STATE_QUERY =
            "UPDATE USUARIO SET estado = ?, intentos_fallidos = ?, "
            + "bloqueado_hasta = ? WHERE id = ?";

    @Override
    public Optional<LoginCredentials> findByEmail(String email, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_USER_QUERY)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(new LoginCredentials(UserDAO.buildUser(resultSet),
                            resultSet.getString("contrasena")));
                }
                return Optional.empty();
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar credenciales. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar credenciales.", exception);
        }
    }

    @Override
    public int updateLoginState(User user, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(
                UPDATE_LOGIN_STATE_QUERY)) {
            statement.setString(1, user.getStatus().name());
            statement.setInt(2, user.getFailedAttempts());
            if (user.getBlockedUntil() == null) {
                statement.setNull(3, Types.TIMESTAMP);
            } else {
                statement.setTimestamp(3, Timestamp.valueOf(user.getBlockedUntil()));
            }
            statement.setInt(4, user.getId());
            return statement.executeUpdate() > 0 ? SUCCESS : FAILURE;
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al actualizar el acceso. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al actualizar el acceso.", exception);
        }
    }
}
