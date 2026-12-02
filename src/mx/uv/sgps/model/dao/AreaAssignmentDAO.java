package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AreaAssignment;
import mx.uv.sgps.service.interfaces.IAreaAssignmentDAO;

/**
 *
 * @author brian
 */
public class AreaAssignmentDAO implements IAreaAssignmentDAO {

    private static final Logger LOGGER =
            Logger.getLogger(AreaAssignmentDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_AREA_ASSIGNMENT_BASE_QUERY =
            "SELECT aa.id, aa.estudiante_id, aa.area_id, aa.fecha_inicio, "
            + "aa.fecha_fin, aa.asignado_por, aa.cerrado_por, aa.motivo_cierre, "
            + "aa.comentario_asignacion FROM ASIGNACION_AREA aa ";

    private static final String INSERT_AREA_ASSIGNMENT_QUERY =
            "INSERT INTO ASIGNACION_AREA (estudiante_id, area_id, asignado_por, "
            + "comentario_asignacion) VALUES (?, ?, ?, ?)";

    private static final String SELECT_AREA_ASSIGNMENT_BY_ID_QUERY =
            SELECT_AREA_ASSIGNMENT_BASE_QUERY
            + "WHERE aa.id = ?";

    private static final String FIND_CURRENT_BY_STUDENT_QUERY =
            SELECT_AREA_ASSIGNMENT_BASE_QUERY
            + "WHERE aa.estudiante_id = ? AND aa.fecha_fin IS NULL";

    private static final String FIND_BY_STUDENT_QUERY =
            SELECT_AREA_ASSIGNMENT_BASE_QUERY
            + "WHERE aa.estudiante_id = ? ORDER BY aa.fecha_inicio DESC, aa.id DESC";

    private static final String COUNT_CURRENT_BY_AREA_QUERY =
            "SELECT COUNT(*) FROM ASIGNACION_AREA WHERE area_id = ? AND "
            + "fecha_fin IS NULL";

    private static final String CLOSE_QUERY =
            "UPDATE ASIGNACION_AREA SET fecha_fin = CURRENT_TIMESTAMP, "
            + "cerrado_por = ?, motivo_cierre = ? WHERE id = ? AND fecha_fin IS "
            + "NULL";

    @Override
    public int create(AreaAssignment areaAssignment) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(areaAssignment, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar la asignación de área.", exception);

            throw new DataAccessException(
                    "Error al registrar la asignación de área.", exception);
        }
    }

    public int create(AreaAssignment areaAssignment, Connection connection)
            throws DataAccessException {
        int generatedId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_AREA_ASSIGNMENT_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, areaAssignment.getStudentId());
            statement.setInt(2, areaAssignment.getAreaId());
            statement.setInt(3, areaAssignment.getAssignedBy());
            statement.setString(4, areaAssignment.getComment());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                generatedId = getGeneratedId(statement);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar la asignación de área.", exception);

            throw new DataAccessException(
                    "Error al registrar la asignación de área.", exception);
        }

        return generatedId;
    }

    @Override
    public Optional<AreaAssignment> findById(int id) throws DataAccessException {
        Optional<AreaAssignment> optionalAreaAssignment = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_AREA_ASSIGNMENT_BY_ID_QUERY)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalAreaAssignment = buildOptionalAreaAssignment(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar la asignación de área.", exception);

            throw new DataAccessException(
                    "Error al consultar la asignación de área.", exception);
        }

        return optionalAreaAssignment;
    }

    @Override
    public Optional<AreaAssignment> findCurrentByStudent(int studentId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findCurrentByStudent(studentId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al consultar la asignación de área vigente.", exception);

            throw new DataAccessException(
                    "Error al consultar la asignación de área vigente.", exception);
        }
    }

    public Optional<AreaAssignment> findCurrentByStudent(int studentId, Connection connection)
            throws DataAccessException {
        Optional<AreaAssignment> optionalAreaAssignment = Optional.empty();

        try (PreparedStatement statement =
                connection.prepareStatement(FIND_CURRENT_BY_STUDENT_QUERY)) {
            statement.setInt(1, studentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalAreaAssignment = buildOptionalAreaAssignment(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar la asignación de área vigente.", exception);

            throw new DataAccessException(
                    "Error al consultar la asignación de área vigente.", exception);
        }

        return optionalAreaAssignment;
    }

    @Override
    public List<AreaAssignment> findByStudent(int studentId) throws DataAccessException {
        List<AreaAssignment> areaAssignments = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_BY_STUDENT_QUERY)) {
            statement.setInt(1, studentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    areaAssignments.add(buildAreaAssignment(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar el historial de asignaciones del estudiante.", exception);

            throw new DataAccessException(
                    "Error al consultar el historial de asignaciones del estudiante.", exception);
        }

        return areaAssignments;
    }

    @Override
    public int countCurrentByArea(int areaId) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return countCurrentByArea(areaId, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al contar las asignaciones vigentes del área.", exception);

            throw new DataAccessException(
                    "Error al contar las asignaciones vigentes del área.", exception);
        }
    }

    public int countCurrentByArea(int areaId, Connection connection) throws DataAccessException {
        int total = 0;

        try (PreparedStatement statement =
                connection.prepareStatement(COUNT_CURRENT_BY_AREA_QUERY)) {
            statement.setInt(1, areaId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    total = resultSet.getInt(1);
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al contar las asignaciones vigentes del área.", exception);

            throw new DataAccessException(
                    "Error al contar las asignaciones vigentes del área.", exception);
        }

        return total;
    }

    @Override
    public int close(AreaAssignment areaAssignment) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return close(areaAssignment, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al cerrar la asignación de área.", exception);

            throw new DataAccessException(
                    "Error al cerrar la asignación de área.", exception);
        }
    }

    public int close(AreaAssignment areaAssignment, Connection connection)
            throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(CLOSE_QUERY)) {
            if (areaAssignment.getClosedBy() != null) {
                statement.setInt(1, areaAssignment.getClosedBy());
            } else {
                statement.setNull(1, Types.INTEGER);
            }
            statement.setString(2, areaAssignment.getClosureReason());
            statement.setInt(3, areaAssignment.getId());

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al cerrar la asignación de área.", exception);

            throw new DataAccessException(
                    "Error al cerrar la asignación de área.", exception);
        }

        return result;
    }

    private int getGeneratedId(PreparedStatement statement)
            throws SQLException {

        try (ResultSet resultSet = statement.getGeneratedKeys()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            } else {
                throw new SQLException(
                        "No se obtuvo el identificador generado.");
            }
        }
    }

    private Optional<AreaAssignment> buildOptionalAreaAssignment(ResultSet resultSet)
            throws SQLException {

        Optional<AreaAssignment> optionalAreaAssignment = Optional.empty();

        if (resultSet.next()) {
            optionalAreaAssignment = Optional.of(buildAreaAssignment(resultSet));
        }

        return optionalAreaAssignment;
    }

    private AreaAssignment buildAreaAssignment(ResultSet resultSet) throws SQLException {

        AreaAssignment areaAssignment = new AreaAssignment();

        areaAssignment.setId(resultSet.getInt("id"));
        areaAssignment.setStudentId(resultSet.getInt("estudiante_id"));
        areaAssignment.setAreaId(resultSet.getInt("area_id"));
        areaAssignment.setAssignedBy(resultSet.getInt("asignado_por"));
        areaAssignment.setClosureReason(resultSet.getString("motivo_cierre"));
        areaAssignment.setComment(resultSet.getString("comentario_asignacion"));

        Timestamp startDate = resultSet.getTimestamp("fecha_inicio");

        if (startDate != null) {
            areaAssignment.setStartDate(startDate.toLocalDateTime());
        }

        Timestamp endDate = resultSet.getTimestamp("fecha_fin");

        if (endDate != null) {
            areaAssignment.setEndDate(endDate.toLocalDateTime());
        }

        int closedBy = resultSet.getInt("cerrado_por");

        if (!resultSet.wasNull()) {
            areaAssignment.setClosedBy(closedBy);
        }

        return areaAssignment;
    }
}