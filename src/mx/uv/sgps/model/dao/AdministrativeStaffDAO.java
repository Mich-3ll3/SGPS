package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AdministrativeStaff;
import mx.uv.sgps.service.interfaces.IAdministrativeStaffDAO;

/**
 *
 * @author m1ch3
 */

public class AdministrativeStaffDAO implements IAdministrativeStaffDAO {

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

    private final DatabaseTransaction transaction;

    public AdministrativeStaffDAO() {
        this.transaction = null;
    }

    public AdministrativeStaffDAO(DatabaseTransaction transaction) {
        this.transaction = Objects.requireNonNull(transaction);
    }

    @Override
    public int create(AdministrativeStaff administrativeStaff) throws DataAccessException {

        if (transaction != null) {
            return create(administrativeStaff, transaction.getConnection());
        }

        try (Connection connection = DataBaseConnection.getConnection()) {

            return create(administrativeStaff, connection);

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al registrar personal administrativo.", exception);
        }
    }

    @Override
    public boolean existsByPersonnelNumber(String personnelNumber) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        EXISTS_STAFF_BY_PERSONNEL_NUMBER_QUERY)) {

            statement.setString(1, personnelNumber);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al verificar el número de personal.", exception);
        }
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
            throw new DataAccessException(
                    "Error al consultar el personal administrativo.", exception);
        }

        if (staffList.isEmpty()) {
            return Collections.emptyList();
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
            throw new DataAccessException(
                    "Error al buscar personal administrativo.", exception);
        }

        if (staffList.isEmpty()) {
            return Collections.emptyList();
        }

        return staffList;
    }

    @Override
    public Optional<AdministrativeStaff> findById(int userId) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_STAFF_BY_ID_QUERY)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return buildOptionalAdministrativeStaff(resultSet);
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar el personal seleccionado.", exception);
        }
    }

    private int create(AdministrativeStaff administrativeStaff,
            Connection connection) throws DataAccessException {

        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_STAFF_QUERY)) {

            statement.setInt(1, administrativeStaff.getUserId());
            statement.setString(2, administrativeStaff.getPersonnelNumber());

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al registrar personal administrativo.", exception);
        }
    }

    private Optional<AdministrativeStaff> buildOptionalAdministrativeStaff(ResultSet resultSet) 
            throws SQLException {

        if (resultSet.next()) {
            return Optional.of(buildAdministrativeStaff(resultSet));
        }

        return Optional.empty();
    }

    private AdministrativeStaff buildAdministrativeStaff(ResultSet resultSet) throws SQLException {

        AdministrativeStaff administrativeStaff = new AdministrativeStaff();

        administrativeStaff.setUserId(resultSet.getInt("id"));
        administrativeStaff.setPersonnelNumber(resultSet.getString("numero_personal"));

        administrativeStaff.setUser(UserDAO.buildUser(resultSet));

        return administrativeStaff;
    }
}