package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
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

    private static final int SUCCESS = 1;
    private static final int NOT_FOUND = -1;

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
            "UPDATE USUARIO SET nombre = ?, "
            + "apellido_paterno = ?, apellido_materno = ? "
            + "WHERE id = ?";

    private static final String UPDATE_USER_STATUS_QUERY =
            "UPDATE USUARIO SET estado = ? WHERE id = ?";

    private static final String SELECT_ACTIVE_EMAILS_BY_ROLE_QUERY =
            "SELECT correo_institucional FROM USUARIO WHERE rol = ? AND estado = "
            + "'ACTIVO' ORDER BY correo_institucional";

    private final Connection connection;

    public UserDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(User user) throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_USER_QUERY, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getInstitutionalEmail());
            statement.setString(2, user.getFirstName());
            statement.setString(3, user.getPaternalSurname());
            statement.setString(4, user.getMaternalSurname());
            statement.setString(5, user.getRole().name());
            statement.setString(6, user.getStatus().name());

            if (statement.executeUpdate() != SUCCESS) {
                throw new DataAccessException(
                        "No se pudo registrar el usuario.", null);
            }

            return getGeneratedUserId(statement);

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al registrar el usuario.", exception);
        }
    }

    @Override
    public int existsByEmail(String institutionalEmail) throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                EXISTS_USER_BY_EMAIL_QUERY)) {

            statement.setString(1, institutionalEmail);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return SUCCESS;
                }

                return NOT_FOUND;
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al verificar el correo institucional.", exception);
        }
    }

    @Override
    public Optional<User> findById(int id) throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_USER_BY_ID_QUERY)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return buildOptionalUser(resultSet);
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar el usuario.", exception);
        }
    }

    @Override
    public int update(User user) throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                UPDATE_USER_QUERY)) {

            statement.setString(1, user.getFirstName());
            statement.setString(2, user.getPaternalSurname());
            statement.setString(3, user.getMaternalSurname());
            statement.setInt(4, user.getId());

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al actualizar el usuario.", exception);
        }
    }

    @Override
    public int updateStatus(int id, UserStatus status)
            throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                UPDATE_USER_STATUS_QUERY)) {

            statement.setString(1, status.name());
            statement.setInt(2, id);

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al actualizar el estado del usuario.", exception);
        }
    }

    private int getGeneratedUserId(PreparedStatement statement) throws SQLException {

        try (ResultSet resultSet = statement.getGeneratedKeys()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }

            throw new SQLException(
                    "No se obtuvo el identificador generado del usuario.");
        }
    }

    private Optional<User> buildOptionalUser(ResultSet resultSet) throws SQLException {

        if (resultSet.next()) {
            return Optional.of(buildUser(resultSet));
        }

        return Optional.empty();
    }

    @Override
    public List<String> findActiveEmailsByRole(UserRole role) throws DataAccessException {
        List<String> emails = new ArrayList<>();

        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ACTIVE_EMAILS_BY_ROLE_QUERY)) {
            statement.setString(1, role.name());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    emails.add(resultSet.getString(1));
                }
            }
        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar los correos de los usuarios.", exception);
        }

        if (emails.isEmpty()) {
            return Collections.emptyList();
        }

        return emails;
    }

    static User buildUser(ResultSet resultSet) throws SQLException {

        User user = new User();

        user.setId(resultSet.getInt("id"));
        user.setInstitutionalEmail(
                resultSet.getString("correo_institucional"));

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