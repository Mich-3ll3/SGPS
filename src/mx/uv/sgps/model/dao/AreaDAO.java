package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.service.interfaces.IAreaDAO;

/**
 *
 * @author m1ch3
 */

public class AreaDAO implements IAreaDAO {

    private static final Logger LOGGER = Logger.getLogger(AreaDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_AREA_QUERY =
            "INSERT INTO AREA (clave, nombre, descripcion, cupo, estado) "
            + "VALUES (?, ?, ?, ?, 'ACTIVO')";

    private static final String EXISTS_AREA_BY_CODE_QUERY =
            "SELECT id FROM AREA WHERE clave = ?";

    private static final String EXISTS_AREA_BY_NAME_QUERY =
            "SELECT id FROM AREA WHERE nombre = ?";

    private static final String SELECT_AREA_QUERY =
            "SELECT id, clave, nombre, descripcion, cupo, estado "
            + "FROM AREA ";

    private static final String SELECT_ALL_AREAS_QUERY =
            SELECT_AREA_QUERY + "ORDER BY nombre";

    private static final String SELECT_ACTIVE_AREAS_QUERY =
            SELECT_AREA_QUERY
            + "WHERE estado = 'ACTIVO' ORDER BY nombre";

    private static final String SEARCH_AREAS_QUERY =
            SELECT_AREA_QUERY
            + "WHERE nombre LIKE ? OR clave LIKE ? "
            + "ORDER BY nombre";

    private static final String SELECT_AREA_BY_ID_QUERY =
            SELECT_AREA_QUERY + "WHERE id = ?";

    @Override
    public int create(Area area) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {

            return create(area, connection);

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar el área.", exception);

            throw new DataAccessException(
                    "Error al registrar el área.", exception);
        }
    }

    public int create(Area area, Connection connection) throws DataAccessException {

        int generatedAreaId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_AREA_QUERY, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, area.getCode());
            statement.setString(2, area.getName());
            statement.setString(3, area.getDescription());
            statement.setInt(4, area.getCapacity());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                generatedAreaId = getGeneratedAreaId(statement);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar el área.", exception);

            throw new DataAccessException(
                    "Error al registrar el área.", exception);
        }

        return generatedAreaId;
    }

    @Override
    public int existsByCode(String code) throws DataAccessException {

        int result = FAILURE;

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(EXISTS_AREA_BY_CODE_QUERY)) {

            statement.setString(1, code);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    result = SUCCESS;
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al verificar la clave del área.", exception);

            throw new DataAccessException(
                    "Error al verificar la clave del área.", exception);
        }

        return result;
    }

    @Override
    public int existsByName(String name) throws DataAccessException {

        int result = FAILURE;

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(EXISTS_AREA_BY_NAME_QUERY)) {

            statement.setString(1, name);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    result = SUCCESS;
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al verificar el nombre del área.", exception);

            throw new DataAccessException(
                    "Error al verificar el nombre del área.", exception);
        }

        return result;
    }

    @Override
    public List<Area> findAll() throws DataAccessException {

        List<Area> areaList = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_ALL_AREAS_QUERY);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                areaList.add(buildArea(resultSet));
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las áreas.", exception);

            throw new DataAccessException(
                    "Error al consultar las áreas.", exception);
        }

        return areaList;
    }

    @Override
    public List<Area> findAllActive() throws DataAccessException {

        List<Area> areaList = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_ACTIVE_AREAS_QUERY);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                areaList.add(buildArea(resultSet));
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las áreas activas.", exception);

            throw new DataAccessException(
                    "Error al consultar las áreas activas.", exception);
        }

        return areaList;
    }

    @Override
    public List<Area> search(String searchTerm) throws DataAccessException {

        List<Area> areaList = new ArrayList<>();
        String searchPattern = "%" + searchTerm + "%";

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SEARCH_AREAS_QUERY)) {

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    areaList.add(buildArea(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al buscar áreas.", exception);

            throw new DataAccessException(
                    "Error al buscar áreas.", exception);
        }

        return areaList;
    }

    @Override
    public Optional<Area> findById(int id) throws DataAccessException {

        Optional<Area> optionalArea = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_AREA_BY_ID_QUERY)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalArea = buildOptionalArea(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar el área seleccionada.", exception);

            throw new DataAccessException(
                    "Error al consultar el área seleccionada.", exception);
        }

        return optionalArea;
    }

    private int getGeneratedAreaId(PreparedStatement statement)
            throws SQLException {

        try (ResultSet resultSet = statement.getGeneratedKeys()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            } else {
                throw new SQLException(
                        "No se obtuvo el identificador generado del área.");
            }
        }
    }

    private Optional<Area> buildOptionalArea(ResultSet resultSet)
            throws SQLException {

        Optional<Area> optionalArea = Optional.empty();

        if (resultSet.next()) {
            optionalArea = Optional.of(buildArea(resultSet));
        }

        return optionalArea;
    }

    private Area buildArea(ResultSet resultSet) throws SQLException {

        Area area = new Area();

        area.setId(resultSet.getInt("id"));
        area.setCode(resultSet.getString("clave"));
        area.setName(resultSet.getString("nombre"));
        area.setDescription(resultSet.getString("descripcion"));
        area.setCapacity(resultSet.getInt("cupo"));
        area.setStatus(RecordStatus.valueOf(resultSet.getString("estado")));

        return area;
    }
}
