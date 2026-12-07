package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Collections;
import java.util.Objects;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.SchoolPeriod;
import mx.uv.sgps.service.interfaces.ISchoolPeriodDAO;

public class SchoolPeriodDAO implements ISchoolPeriodDAO {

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

    private final Connection connection;

    public SchoolPeriodDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(SchoolPeriod schoolPeriod)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_QUERY,
                        Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, schoolPeriod.getCode());
            int affectedRows = statement.executeUpdate();
            if (affectedRows == 1) {
                return getGeneratedId(statement);
            }
            throw new DataAccessException("No se obtuvo el identificador del registro.", null);
        } catch (SQLException exception) {
            throw new DataAccessException("Error al registrar periodo escolar.", exception);
        }
    }

    @Override
    public Optional<SchoolPeriod> findById(int id)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_BY_ID_QUERY)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readOptional(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar periodo escolar.", exception);
        }
    }

    @Override
    public List<SchoolPeriod> findAll()
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ALL_QUERY)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                return readAll(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar registros.", exception);
        }
    }

    @Override
    public int findIdByCode(String code)
            throws DataAccessException {
        try (PreparedStatement statement =
                connection.prepareStatement(SELECT_ID_BY_CODE_QUERY + " FOR UPDATE")) {
            statement.setString(1, code);
            try (ResultSet resultSet = statement.executeQuery()) {
                return readId(resultSet);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar periodo.", exception);
        }
    }

    @Override
    public int findOrCreate(String code)
            throws DataAccessException {
        try (PreparedStatement statement = connection.prepareStatement(UPSERT_QUERY)) {
            statement.setString(1, code);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DataAccessException("Error al obtener el periodo.", exception);
        }
        return findIdByCode(code);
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
        if (values.isEmpty()) {
            return Collections.emptyList();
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
