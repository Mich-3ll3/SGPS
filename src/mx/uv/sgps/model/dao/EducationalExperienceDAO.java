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
import mx.uv.sgps.model.pojo.EducationalExperience;
import mx.uv.sgps.model.pojo.SubjectStatus;
import mx.uv.sgps.service.interfaces.IEducationalExperienceDAO;

/**
 *
 * @author brian
 */
public class EducationalExperienceDAO implements IEducationalExperienceDAO {

    private static final Logger LOGGER =
            Logger.getLogger(EducationalExperienceDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String SELECT_EDUCATIONAL_EXPERIENCE_BASE_QUERY =
            "SELECT id, clave, nombre, descripcion, estado FROM "
            + "EXPERIENCIA_EDUCATIVA ";

    private static final String INSERT_EDUCATIONAL_EXPERIENCE_QUERY =
            "INSERT INTO EXPERIENCIA_EDUCATIVA (clave, nombre, descripcion, "
            + "estado) VALUES (?, ?, ?, ?)";

    private static final String SELECT_EDUCATIONAL_EXPERIENCE_BY_ID_QUERY =
            SELECT_EDUCATIONAL_EXPERIENCE_BASE_QUERY
            + "WHERE id = ?";

    private static final String UPDATE_EDUCATIONAL_EXPERIENCE_QUERY =
            "UPDATE EXPERIENCIA_EDUCATIVA SET clave = ?, nombre = ?, descripcion "
            + "= ? WHERE id = ?";

    private static final String FIND_ALL_QUERY =
            SELECT_EDUCATIONAL_EXPERIENCE_BASE_QUERY
            + "ORDER BY nombre";

    private static final String FIND_ACTIVE_QUERY =
            SELECT_EDUCATIONAL_EXPERIENCE_BASE_QUERY
            + "WHERE estado = 'ACTIVA' ORDER BY nombre";

    private static final String UPDATE_STATUS_QUERY =
            "UPDATE EXPERIENCIA_EDUCATIVA SET estado = ? WHERE id = ?";

    private static final String EXISTS_BY_CODE_QUERY =
            "SELECT id FROM EXPERIENCIA_EDUCATIVA WHERE clave = ?";

    @Override
    public int create(EducationalExperience educationalExperience) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return create(educationalExperience, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar la experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al registrar la experiencia educativa.", exception);
        }
    }

    public int create(EducationalExperience educationalExperience, Connection connection)
            throws DataAccessException {
        int generatedId = FAILURE;

        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_EDUCATIONAL_EXPERIENCE_QUERY, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, educationalExperience.getCode());
            statement.setString(2, educationalExperience.getName());
            statement.setString(3, educationalExperience.getDescription());
            statement.setString(4, educationalExperience.getStatus().name());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                generatedId = getGeneratedId(statement);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar la experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al registrar la experiencia educativa.", exception);
        }

        return generatedId;
    }

    @Override
    public Optional<EducationalExperience> findById(int id) throws DataAccessException {
        Optional<EducationalExperience> optionalEducationalExperience = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_EDUCATIONAL_EXPERIENCE_BY_ID_QUERY)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalEducationalExperience = buildOptionalEducationalExperience(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar la experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al consultar la experiencia educativa.", exception);
        }

        return optionalEducationalExperience;
    }

    @Override
    public int update(EducationalExperience educationalExperience) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return update(educationalExperience, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar la experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al actualizar la experiencia educativa.", exception);
        }
    }

    public int update(EducationalExperience educationalExperience, Connection connection)
            throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_EDUCATIONAL_EXPERIENCE_QUERY)) {
            statement.setString(1, educationalExperience.getCode());
            statement.setString(2, educationalExperience.getName());
            statement.setString(3, educationalExperience.getDescription());
            statement.setInt(4, educationalExperience.getId());

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar la experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al actualizar la experiencia educativa.", exception);
        }

        return result;
    }

    @Override
    public List<EducationalExperience> findAll() throws DataAccessException {
        List<EducationalExperience> educationalExperiences = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_ALL_QUERY)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    educationalExperiences.add(buildEducationalExperience(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las experiencias educativas.", exception);

            throw new DataAccessException(
                    "Error al consultar las experiencias educativas.", exception);
        }

        return educationalExperiences;
    }

    @Override
    public List<EducationalExperience> findActive() throws DataAccessException {
        List<EducationalExperience> educationalExperiences = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(FIND_ACTIVE_QUERY)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    educationalExperiences.add(buildEducationalExperience(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar las experiencias educativas activas.", exception);

            throw new DataAccessException(
                    "Error al consultar las experiencias educativas activas.", exception);
        }

        return educationalExperiences;
    }

    @Override
    public int updateStatus(int id, SubjectStatus status) throws DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            return updateStatus(id, status, connection);
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar el estado de la experiencia "
                    + "educativa.", exception);

            throw new DataAccessException(
                    "Error al actualizar el estado de la experiencia educativa.", exception);
        }
    }

    public int updateStatus(int id, SubjectStatus status, Connection connection)
            throws DataAccessException {
        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_STATUS_QUERY)) {
            statement.setString(1, status.name());
            statement.setInt(2, id);

            if (statement.executeUpdate() > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar el estado de la experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al actualizar el estado de la experiencia educativa.", exception);
        }

        return result;
    }

    @Override
    public int existsByCode(String code) throws DataAccessException {
        int result = FAILURE;

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(EXISTS_BY_CODE_QUERY)) {
            statement.setString(1, code);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    result = SUCCESS;
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al verificar la clave de la experiencia educativa.", exception);

            throw new DataAccessException(
                    "Error al verificar la clave de la experiencia educativa.", exception);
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

    private Optional<EducationalExperience> buildOptionalEducationalExperience(ResultSet resultSet)
            throws SQLException {

        Optional<EducationalExperience> optionalEducationalExperience = Optional.empty();

        if (resultSet.next()) {
            optionalEducationalExperience = Optional.of(buildEducationalExperience(resultSet));
        }

        return optionalEducationalExperience;
    }

    private EducationalExperience buildEducationalExperience(ResultSet resultSet)
            throws SQLException {

        EducationalExperience educationalExperience = new EducationalExperience();

        educationalExperience.setId(resultSet.getInt("id"));
        educationalExperience.setCode(resultSet.getString("clave"));
        educationalExperience.setName(resultSet.getString("nombre"));
        educationalExperience.setDescription(resultSet.getString("descripcion"));
        educationalExperience.setStatus(SubjectStatus.valueOf(resultSet.getString("estado")));

        return educationalExperience;
    }
}
