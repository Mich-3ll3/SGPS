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
import mx.uv.sgps.model.pojo.SchoolPeriod;
import mx.uv.sgps.service.interfaces.ISchoolPeriodDAO;

public class SchoolPeriodDAO implements ISchoolPeriodDAO {

    private static final Logger LOGGER =
            Logger.getLogger(SchoolPeriodDAO.class.getName());
    private static final int FAILURE = -1;

    private static final String INSERT_QUERY =
            "INSERT INTO PERIODO_ESCOLAR (clave) VALUES (?)";

    private static final String UPSERT_QUERY =
            "INSERT INTO PERIODO_ESCOLAR (clave) VALUES (?) "
            + "ON DUPLICATE KEY UPDATE clave = clave";

    private static final String SELECT_BY_ID_QUERY =
            "SELECT id, clave FROM PERIODO_ESCOLAR WHERE id = ?";

    private static final String SELECT_ALL_QUERY =
            "SELECT id, clave FROM PERIODO_ESCOLAR ORDER BY id";

    private static final String SELECT_ID_BY_CODE_QUERY =
            "SELECT id FROM PERIODO_ESCOLAR WHERE clave = ?";

    @Override
    public int create(SchoolPeriod schoolPeriod) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(schoolPeriod, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al registrar periodo escolar.", exception);
        }
    }

    public int create(SchoolPeriod schoolPeriod, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_QUERY,
                        Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, schoolPeriod.getCode());
            int affectedRows = statement.executeUpdate();
            if (affectedRows > 0) {
                return getGeneratedId(statement);
            }
            return FAILURE;
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al registrar periodo escolar. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al registrar periodo escolar.", exception);
        }
    }

    @Override
    public Optional<SchoolPeriod> findById(int id) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findById(id, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar periodo escolar.", exception);
        }
    }

    public Optional<SchoolPeriod> findById(int id, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_ID_QUERY)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readOptional(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar periodo escolar. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar periodo escolar.", exception);
        }
    }

    @Override
    public List<SchoolPeriod> findAll()
            throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                connection.prepareStatement(SELECT_ALL_QUERY)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar registros. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar registros.", exception);
        }
    }

    @Override
    public int findIdByCode(String code) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findIdByCode(code, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al gestionar la conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar periodo.", exception);
        }
    }

    public int findIdByCode(String code, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ID_BY_CODE_QUERY)) {
            statement.setString(1, code);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readId(resultSet);
            }
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al consultar periodo. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al consultar periodo.", exception);
        }
    }

    @Override
    public int findOrCreate(String code) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return findOrCreate(code, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error de conexión. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al obtener el periodo.", exception);
        }
    }

    public int findOrCreate(String code, Connection connection)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(UPSERT_QUERY)) {
            statement.setString(1, code);
            statement.executeUpdate();
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Error al obtener el periodo. SQLState: {0}",
                    exception.getSQLState());
            throw new DataAccessException("Error al obtener el periodo.", exception);
        }
        return findIdByCode(code, connection);
    }

    private int getGeneratedId(PreparedStatement statement) throws SQLException {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            } else {
                throw new SQLException("No se obtuvo el identificador generado.");
            }
        }
    }

    private int readId(ResultSet resultSet) throws SQLException {
        if (resultSet.next()) {
            return resultSet.getInt(1);
        }
        return FAILURE;
    }

    private Optional<SchoolPeriod> readOptional(ResultSet resultSet) throws SQLException {
        if (resultSet.next()) {
            return Optional.of(buildSchoolPeriod(resultSet));
        }
        return Optional.empty();
    }

    private List<SchoolPeriod> readAll(ResultSet resultSet) throws SQLException {
        List<SchoolPeriod> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(buildSchoolPeriod(resultSet));
        }
        return values;
    }

    private SchoolPeriod buildSchoolPeriod(ResultSet resultSet) throws SQLException {
        SchoolPeriod value = new SchoolPeriod();
        value.setId(resultSet.getInt("id"));
        value.setCode(resultSet.getString("clave"));
        return value;
    }
}
