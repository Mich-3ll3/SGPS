/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.service.interfaces.IUserDAO;

/**
 *
 * @author m1ch3
 */

public class UserDAO implements IUserDAO {

    private static final Logger LOGGER = Logger.getLogger(UserDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_USER_QUERY =
            "INSERT INTO USUARIO (correo_institucional, nombre, "
            + "apellido_paterno, apellido_materno, rol, estado) "
            + "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SELECT_USER_BY_ID_QUERY =
        "SELECT id, correo_institucional, nombre, "
        + "apellido_paterno, apellido_materno, rol, estado, "
        + "intentos_fallidos, bloqueado_hasta, fecha_registro "
        + "FROM USUARIO WHERE id = ?";

    private static final String EXISTS_USER_BY_EMAIL_QUERY =
            "SELECT id FROM USUARIO WHERE correo_institucional = ?";

    private static final String UPDATE_USER_QUERY =
            "UPDATE USUARIO SET correo_institucional = ?, "
            + "nombre = ?, apellido_paterno = ?, apellido_materno = ? "
            + "WHERE id = ?";

    private static final String UPDATE_USER_STATUS_QUERY =
            "UPDATE USUARIO SET estado = ? WHERE id = ?";

    @Override
    public int create(User user) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(user, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar el usuario.", exception);

            throw new DataAccessException(
                    "Error al registrar el usuario.", exception);
        }
    }
    
    public int create(User user, Connection connection) throws DataAccessException {

        int generatedUserId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_USER_QUERY, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getInstitutionalEmail());
            statement.setString(2, user.getFirstName());
            statement.setString(3, user.getPaternalSurname());
            statement.setString(4, user.getMaternalSurname());
            statement.setString(5, user.getRole().name());
            statement.setString(6, user.getStatus().name());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                generatedUserId = getGeneratedUserId(statement);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar el usuario.", exception);

            throw new DataAccessException(
                    "Error al registrar el usuario.", exception);
        }

        return generatedUserId;
    }

    @Override
    public int existsByEmail(String institutionalEmail) throws DataAccessException {

        int result = FAILURE;

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(EXISTS_USER_BY_EMAIL_QUERY)) {

            statement.setString(1, institutionalEmail);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    result = SUCCESS;
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al verificar el correo institucional.", exception);

            throw new DataAccessException(
                    "Error al verificar el correo institucional.", exception);
        }

        return result;
    }

    @Override
    public Optional<User> findById(int id) throws DataAccessException {

        Optional<User> optionalUser = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_USER_BY_ID_QUERY)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalUser = buildOptionalUser(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar el usuario.", exception);

            throw new DataAccessException(
                    "Error al consultar el usuario.", exception);
        }

        return optionalUser;
    }

    @Override
    public int update(User user) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return update(user, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar el usuario.", exception);

            throw new DataAccessException(
                    "Error al actualizar el usuario.", exception);
        }
    }

    public int update(User user, Connection connection)
            throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_USER_QUERY)) {

            statement.setString(1, user.getInstitutionalEmail());
            statement.setString(2, user.getFirstName());
            statement.setString(3, user.getPaternalSurname());
            statement.setString(4, user.getMaternalSurname());
            statement.setInt(5, user.getId());

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar el usuario.", exception);

            throw new DataAccessException(
                    "Error al actualizar el usuario.", exception);
        }

        return result;
    }

    @Override
    public int updateStatus(int id, UserStatus status)
            throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            return updateStatus(id, status, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar el estado.", exception);

            throw new DataAccessException(
                    "Error al actualizar el estado del usuario.", exception);
        }
    }

    public int updateStatus(int id, UserStatus status, Connection connection)
            throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_USER_STATUS_QUERY)) {

            statement.setString(1, status.name());
            statement.setInt(2, id);

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar el estado del usuario.", exception);

            throw new DataAccessException(
                    "Error al actualizar el estado del usuario.", exception);
        }

        return result;
    }

    private int getGeneratedUserId(PreparedStatement statement) throws SQLException {

        try (ResultSet resultSet = statement.getGeneratedKeys()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            } else {
                throw new SQLException(
                        "No se obtuvo el identificador generado del usuario.");
            }
        }
    }

    private Optional<User> buildOptionalUser(ResultSet resultSet)
            throws SQLException {

        Optional<User> optionalUser = Optional.empty();

        if (resultSet.next()) {
            optionalUser = Optional.of(buildUser(resultSet));
        }

        return optionalUser;
    }

    private User buildUser(ResultSet resultSet) throws SQLException {

        User user = new User();

        user.setId(resultSet.getInt("id"));
        user.setInstitutionalEmail(resultSet.getString("correo_institucional"));
        user.setFirstName(resultSet.getString("nombre"));
        user.setPaternalSurname(resultSet.getString("apellido_paterno"));
        user.setMaternalSurname(resultSet.getString("apellido_materno"));
        user.setRole(UserRole.valueOf(resultSet.getString("rol")));
        user.setStatus(UserStatus.valueOf(resultSet.getString("estado")));
        user.setFailedAttempts(resultSet.getInt("intentos_fallidos"));

        Timestamp blockedUntil = resultSet.getTimestamp("bloqueado_hasta");
        Timestamp registrationDate = resultSet.getTimestamp("fecha_registro");

        if (blockedUntil != null) {
            user.setBlockedUntil(blockedUntil.toLocalDateTime());
        }

        if (registrationDate != null) {
            user.setRegistrationDate(registrationDate.toLocalDateTime());
        }

        return user;
    }
}
