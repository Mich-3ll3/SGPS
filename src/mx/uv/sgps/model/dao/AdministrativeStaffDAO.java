package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AdministrativeStaff;
import mx.uv.sgps.service.interfaces.IAdministrativeStaffDAO;

/**
 *
 * @author m1ch3
 */

public class AdministrativeStaffDAO implements IAdministrativeStaffDAO {

    private static final Logger LOGGER =
            Logger.getLogger(AdministrativeStaffDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_STAFF_QUERY =
            "INSERT INTO PERSONAL_ADMINISTRATIVO "
            + "(usuario_id, numero_personal) VALUES (?, ?)";

    private static final String EXISTS_STAFF_BY_PERSONNEL_NUMBER_QUERY =
            "SELECT usuario_id FROM PERSONAL_ADMINISTRATIVO "
            + "WHERE numero_personal = ?";

    private static final String SELECT_STAFF_QUERY =
            "SELECT u.id, u.correo_institucional, u.nombre, "
            + "u.apellido_paterno, u.apellido_materno, u.rol, "
            + "u.estado, u.intentos_fallidos, u.bloqueado_hasta, "
            + "u.fecha_registro, p.numero_personal "
            + "FROM PERSONAL_ADMINISTRATIVO p "
            + "INNER JOIN USUARIO u ON p.usuario_id = u.id ";

    private static final String SELECT_ALL_STAFF_QUERY =
            SELECT_STAFF_QUERY
            + "ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String SEARCH_STAFF_QUERY =
            SELECT_STAFF_QUERY
            + "WHERE CONCAT_WS(' ', u.nombre, u.apellido_paterno, "
            + "u.apellido_materno) LIKE ? "
            + "OR u.correo_institucional LIKE ? "
            + "OR p.numero_personal LIKE ? "
            + "ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String SELECT_STAFF_BY_ID_QUERY =
            SELECT_STAFF_QUERY + "WHERE u.id = ?";

    private static final String UPDATE_STAFF_QUERY =
            "UPDATE PERSONAL_ADMINISTRATIVO SET numero_personal = ? "
            + "WHERE usuario_id = ?";

    @Override
    public int create(AdministrativeStaff administrativeStaff) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(administrativeStaff, connection);

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar personal administrativo.",
                    exception);

            throw new DataAccessException(
                    "Error al registrar personal administrativo.", exception);
        }
    }

    public int create(AdministrativeStaff administrativeStaff,Connection connection) 
            throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_STAFF_QUERY)) {

            statement.setInt(1, administrativeStaff.getUserId());
            statement.setString(2, administrativeStaff.getPersonnelNumber());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar personal administrativo.", exception);

            throw new DataAccessException(
                    "Error al registrar personal administrativo.", exception);
        }

        return result;
    }

    @Override
    public int existsByPersonnelNumber(String personnelNumber) throws DataAccessException {

        int result = FAILURE;

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        EXISTS_STAFF_BY_PERSONNEL_NUMBER_QUERY)) {

            statement.setString(1, personnelNumber);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    result = SUCCESS;
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al verificar el número de personal.", exception);

            throw new DataAccessException(
                    "Error al verificar el número de personal.", exception);
        }

        return result;
    }

    @Override
    public List<AdministrativeStaff> findAll() throws DataAccessException {

        List<AdministrativeStaff> staffList = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_ALL_STAFF_QUERY);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                staffList.add(buildAdministrativeStaff(resultSet));
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar el personal administrativo.", exception);

            throw new DataAccessException(
                    "Error al consultar el personal administrativo.", exception);
        }

        return staffList;
    }

    @Override
    public List<AdministrativeStaff> search(String searchTerm) throws DataAccessException {

        List<AdministrativeStaff> staffList = new ArrayList<>();
        String searchPattern = "%" + searchTerm + "%";

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SEARCH_STAFF_QUERY)) {

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);
            statement.setString(3, searchPattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    staffList.add(buildAdministrativeStaff(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al buscar personal administrativo.", exception);

            throw new DataAccessException(
                    "Error al buscar personal administrativo.", exception);
        }

        return staffList;
    }

    @Override
    public Optional<AdministrativeStaff> findById(int userId) throws DataAccessException {

        Optional<AdministrativeStaff> optionalStaff = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_STAFF_BY_ID_QUERY)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalStaff = buildOptionalAdministrativeStaff(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar el personal seleccionado.", exception);

            throw new DataAccessException(
                    "Error al consultar el personal seleccionado.", exception);
        }

        return optionalStaff;
    }

    @Override
    public int update(AdministrativeStaff administrativeStaff) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {
            return update(administrativeStaff, connection);

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar personal administrativo.",
                    exception);

            throw new DataAccessException(
                    "Error al actualizar personal administrativo.", exception);
        }
    }

    public int update(AdministrativeStaff administrativeStaff,
            Connection connection) throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(UPDATE_STAFF_QUERY)) {

            statement.setString(1, administrativeStaff.getPersonnelNumber());
            statement.setInt(2, administrativeStaff.getUserId());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar personal administrativo.", exception);

            throw new DataAccessException(
                    "Error al actualizar personal administrativo.", exception);
        }

        return result;
    }

    private Optional<AdministrativeStaff> buildOptionalAdministrativeStaff(ResultSet resultSet) 
            throws SQLException {

        Optional<AdministrativeStaff> optionalStaff = Optional.empty();

        if (resultSet.next()) {
            optionalStaff = Optional.of(buildAdministrativeStaff(resultSet));
        }

        return optionalStaff;
    }

    private AdministrativeStaff buildAdministrativeStaff(ResultSet resultSet) throws SQLException {

        AdministrativeStaff administrativeStaff = new AdministrativeStaff();

        administrativeStaff.setUserId(resultSet.getInt("id"));
        administrativeStaff.setPersonnelNumber(resultSet.getString("numero_personal"));
        administrativeStaff.setUser(UserDAO.buildUser(resultSet));

        return administrativeStaff;
    }
}