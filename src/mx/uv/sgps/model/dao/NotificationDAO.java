package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Notification;
import mx.uv.sgps.service.interfaces.INotificationDAO;

/**
 *
 * @author brian
 */
public class NotificationDAO implements INotificationDAO {

    private static final Logger LOGGER =
            Logger.getLogger(NotificationDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_NOTIFICATION_BASE_QUERY =
            "SELECT n.id, n.usuario_id, n.titulo, n.tipo, n.mensaje, n.leida, "
            + "n.fecha_lectura, n.referencia_tipo, n.referencia_id, "
            + "n.fecha_creacion FROM NOTIFICACION n ";

    private static final String INSERT_NOTIFICATION_QUERY =
            "INSERT INTO NOTIFICACION (usuario_id, titulo, tipo, mensaje, "
            + "referencia_tipo, referencia_id) VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SELECT_NOTIFICATION_BY_ID_QUERY =
            SELECT_NOTIFICATION_BASE_QUERY
            + "WHERE n.id = ?";

    private static final String FIND_BY_USER_QUERY =
            SELECT_NOTIFICATION_BASE_QUERY
            + "WHERE n.usuario_id = ? ORDER BY n.fecha_creacion DESC, n.id DESC";

    private static final String FIND_UNREAD_BY_USER_QUERY =
            SELECT_NOTIFICATION_BASE_QUERY
            + "WHERE n.usuario_id = ? AND n.leida = FALSE ORDER BY "
            + "n.fecha_creacion DESC, n.id DESC";

    private static final String COUNT_UNREAD_BY_USER_QUERY =
            "SELECT COUNT(*) FROM NOTIFICACION WHERE usuario_id = ? AND leida = "
            + "FALSE";

    private static final String MARK_AS_READ_QUERY =
            "UPDATE NOTIFICACION SET leida = TRUE, fecha_lectura = "
            + "CURRENT_TIMESTAMP WHERE id = ? AND leida = FALSE";

    private static final String MARK_ALL_AS_READ_BY_USER_QUERY =
            "UPDATE NOTIFICACION SET leida = TRUE, fecha_lectura = "
            + "CURRENT_TIMESTAMP WHERE usuario_id = ? AND leida = FALSE";

    @Override
    public int create(Notification notification) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(notification, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar la notificación.", exception);

            throw new DataAccessException(
                    "Error al registrar la notificación.", exception);
        }
    }

    public int create(Notification notification, Connection connection) throws DataAccessException {
        int generatedId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_NOTIFICATION_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, notification.getUserId());
            statement.setString(2, notification.getTitle());
            statement.setString(3, notification.getType());
            statement.setString(4, notification.getMessage());
            statement.setString(5, notification.getReferenceType());
            if (notification.getReferenceId() != null) {
                statement.setInt(6, notification.getReferenceId());
            } else {
                statement.setNull(6, Types.INTEGER);
            }

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                generatedId = getGeneratedId(statement);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar la notificación.", exception);

            throw new DataAccessException(
                    "Error al registrar la notificación.", exception);
        }

        return generatedId;
    }

    private int getGeneratedId(PreparedStatement statement)
            throws SQLException {

        try (ResultSet resultSet = statement.getGeneratedKeys()) {

            if (resultSet.next()) {
                return (int) resultSet.getLong(1);
            } else {
                throw new SQLException(
                        "No se obtuvo el identificador generado.");
            }
        }
    }

    private Optional<Notification> buildOptionalNotification(ResultSet resultSet)
            throws SQLException {

        Optional<Notification> optionalNotification = Optional.empty();

        if (resultSet.next()) {
            optionalNotification = Optional.of(buildNotification(resultSet));
        }

        return optionalNotification;
    }

    private Notification buildNotification(ResultSet resultSet) throws SQLException {

        Notification notification = new Notification();

        notification.setId(resultSet.getLong("id"));
        notification.setUserId(resultSet.getInt("usuario_id"));
        notification.setTitle(resultSet.getString("titulo"));
        notification.setType(resultSet.getString("tipo"));
        notification.setMessage(resultSet.getString("mensaje"));
        notification.setRead(resultSet.getBoolean("leida"));
        notification.setReferenceType(resultSet.getString("referencia_tipo"));

        Timestamp readDate = resultSet.getTimestamp("fecha_lectura");

        if (readDate != null) {
            notification.setReadDate(readDate.toLocalDateTime());
        }

        int referenceId = resultSet.getInt("referencia_id");

        if (!resultSet.wasNull()) {
            notification.setReferenceId(referenceId);
        }

        Timestamp creationDate = resultSet.getTimestamp("fecha_creacion");

        if (creationDate != null) {
            notification.setCreationDate(creationDate.toLocalDateTime());
        }

        return notification;
    }
}
