package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.service.interfaces.IAreaDAO;

/**
 *
 * @author m1ch3
 */

public class AreaDAO implements IAreaDAO {

    private static final int EXISTS = 1;
    private static final int NOT_FOUND = -1;
    private static final int SUCCESS = 1;
    private static final int MYSQL_DUPLICATE_KEY = 1062;
    private static final String INSERT = "INSERT INTO AREA (clave, nombre, descripcion, estado) "
            + "VALUES (?, ?, ?, 'ACTIVO')";
    private static final String EXISTS_CODE = "SELECT id FROM AREA WHERE clave = ?";
    private static final String EXISTS_NAME = "SELECT id FROM AREA WHERE nombre = ?";
    private static final String SELECT = "SELECT id, clave, nombre, descripcion, cupo, estado FROM AREA ";
    private static final String ORDER = "ORDER BY nombre";
    private static final String SELECT_ALL = SELECT + ORDER;
    private static final String SELECT_ACTIVE = SELECT + "WHERE estado = 'ACTIVO' " + ORDER;
    private static final String SEARCH = SELECT + "WHERE nombre LIKE ? OR clave LIKE ? " + ORDER;
    private static final String SELECT_ID = SELECT + "WHERE id = ?";
    private static final String LOCK_ID = SELECT_ID + " FOR UPDATE";
    private final Connection connection;

    public AreaDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(Area area) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, area.getCode());
            statement.setString(2, area.getName());
            statement.setString(3, area.getDescription());
            if (statement.executeUpdate() != SUCCESS) {
                throw new DataAccessException("No se pudo registrar el área.", null);
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("No se obtuvo el identificador del área.");
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al registrar el área.", exception);
        }
    }

    @Override
    public int existsByCode(String code) throws DataAccessException {
        return exists(EXISTS_CODE, code);
    }

    @Override
    public int existsByName(String name) throws DataAccessException {
        return exists(EXISTS_NAME, name);
    }

    private int exists(String query, String value) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, value);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return EXISTS;
                }
                return NOT_FOUND;
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al verificar si existe el área.", exception);
        }
    }

    @Override
    public List<Area> findAll() throws DataAccessException {
        return queryAreas(SELECT_ALL);
    }

    @Override
    public List<Area> findAllActive() throws DataAccessException {
        return queryAreas(SELECT_ACTIVE);
    }

    private List<Area> queryAreas(String query) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(query);
                ResultSet result = statement.executeQuery()) {
            return readAreas(result);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar las áreas.", exception);
        }
    }

    @Override
    public List<Area> search(String searchTerm) throws DataAccessException {
        String pattern = "%" + searchTerm + "%";
        try (PreparedStatement statement = connection.prepareStatement(SEARCH)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            try (ResultSet result = statement.executeQuery()) {
                return readAreas(result);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al buscar áreas.", exception);
        }
    }

    @Override
    public Optional<Area> findById(int id) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_ID)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(buildArea(result));
                }
                return Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar el área.", exception);
        }
    }

    @Override
    public Optional<Area> lockById(int id) throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_ID)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(buildArea(result));
                }
                return Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar el área.", exception);
        }
    }

    private List<Area> readAreas(ResultSet result) throws SQLException {
        List<Area> areas = new ArrayList<>();
        while (result.next()) {
            areas.add(buildArea(result));
        }
        if (areas.isEmpty()) {
            return Collections.emptyList();
        }
        return areas;
    }

    public static boolean isDuplicateKey(DataAccessException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof SQLException
                    && ((SQLException) cause).getErrorCode() == MYSQL_DUPLICATE_KEY) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private Area buildArea(ResultSet result) throws SQLException {
        Area area = new Area();
        area.setId(result.getInt("id"));
        area.setCode(result.getString("clave"));
        area.setName(result.getString("nombre"));
        area.setDescription(result.getString("descripcion"));
        area.setCapacity(result.getInt("cupo"));
        area.setStatus(RecordStatus.valueOf(result.getString("estado")));
        return area;
    }
}

