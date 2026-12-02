package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.service.interfaces.IAuditLogDAO;

/**
 *
 * @author m1ch3
 */

public class AuditLogDAO implements IAuditLogDAO {

    private static final Logger LOGGER =
            Logger.getLogger(AuditLogDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_AUDIT_LOG_QUERY =
            "INSERT INTO BITACORA_AUDITORIA "
            + "(usuario_id, nombre_actor, rol_actor, accion, "
            + "entidad, registro_id, detalle) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SELECT_ALL_AUDIT_LOGS_QUERY =
            "SELECT id, usuario_id, nombre_actor, rol_actor, "
            + "accion, entidad, registro_id, detalle, fecha "
            + "FROM BITACORA_AUDITORIA "
            + "ORDER BY fecha DESC, id DESC";

    @Override
    public int create(AuditLog auditLog) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(auditLog, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar la auditoría.", exception);

            throw new DataAccessException(
                    "Error al registrar la auditoría.", exception);
        }
    }

    public int create(AuditLog auditLog, Connection connection) throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_AUDIT_LOG_QUERY)) {

            statement.setInt(1, auditLog.getUserId());
            statement.setString(2, auditLog.getActorName());
            statement.setString(3, auditLog.getActorRole().name());
            statement.setString(4, auditLog.getAction());
            statement.setString(5, auditLog.getEntity());

            if (auditLog.getRecordId() != null) {
                statement.setInt(6, auditLog.getRecordId());
            } else {
                statement.setNull(6, Types.INTEGER);
            }

            statement.setString(7, auditLog.getDetail());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar la auditoría.", exception);

            throw new DataAccessException(
                    "Error al registrar la auditoría.", exception);
        }

        return result;
    }

    @Override
    public List<AuditLog> findAll() throws DataAccessException {

        List<AuditLog> auditLogs = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_ALL_AUDIT_LOGS_QUERY);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                auditLogs.add(buildAuditLog(resultSet));
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar la bitácora de auditoría.", exception);

            throw new DataAccessException(
                    "Error al consultar la bitácora de auditoría.", exception);
        }

        return auditLogs;
    }

    private AuditLog buildAuditLog(ResultSet resultSet) throws SQLException {

        AuditLog auditLog = new AuditLog();

        auditLog.setId(resultSet.getInt("id"));
        auditLog.setUserId(resultSet.getInt("usuario_id"));
        auditLog.setActorName(resultSet.getString("nombre_actor"));
        auditLog.setActorRole(
                UserRole.valueOf(resultSet.getString("rol_actor")));
        auditLog.setAction(resultSet.getString("accion"));
        auditLog.setEntity(resultSet.getString("entidad"));

        int recordId = resultSet.getInt("registro_id");

        if (!resultSet.wasNull()) {
            auditLog.setRecordId(recordId);
        }

        auditLog.setDetail(resultSet.getString("detalle"));
        auditLog.setDate(
                resultSet.getTimestamp("fecha").toLocalDateTime());

        return auditLog;
    }
}
