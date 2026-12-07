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

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.service.interfaces.ITutorDAO;

/**
 *
 * @author m1ch3
 */

public class TutorDAO implements ITutorDAO {

    private static final String INSERT_TUTOR_QUERY =
            "INSERT INTO TUTOR "
            + "(usuario_id, numero_personal) "
            + "VALUES (?, ?)";

    private static final String EXISTS_TUTOR_BY_PERSONNEL_NUMBER_QUERY =
            "SELECT usuario_id FROM TUTOR "
            + "WHERE numero_personal = ?";

    private static final String SELECT_TUTOR_QUERY =
            "SELECT u.id, u.correo_institucional, u.nombre, "
            + "u.apellido_paterno, u.apellido_materno, u.rol, "
            + "u.estado, u.intentos_fallidos, u.bloqueado_hasta, "
            + "u.fecha_registro, t.numero_personal "
            + "FROM TUTOR t "
            + "INNER JOIN USUARIO u ON t.usuario_id = u.id ";

    private static final String SELECT_ALL_TUTORS_QUERY =
            SELECT_TUTOR_QUERY
            + "ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String SELECT_ACTIVE_TUTORS_QUERY =
            SELECT_TUTOR_QUERY + "WHERE u.estado = 'ACTIVO' "
            + "ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String SEARCH_TUTORS_QUERY =
            SELECT_TUTOR_QUERY
            + "WHERE CONCAT_WS(' ', u.nombre, u.apellido_paterno, "
            + "u.apellido_materno) LIKE ? "
            + "OR t.numero_personal LIKE ? "
            + "OR u.correo_institucional LIKE ? "
            + "ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String SELECT_TUTOR_BY_ID_QUERY =
            SELECT_TUTOR_QUERY + "WHERE u.id = ?";

    private final Connection connection;

    public TutorDAO(DatabaseTransaction transaction) {
        connection = Objects.requireNonNull(transaction).getConnection();
    }

    @Override
    public int create(Tutor tutor) throws DataAccessException {

        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_TUTOR_QUERY)) {

            statement.setInt(1, tutor.getUserId());
            statement.setString(2, tutor.getPersonnelNumber());

            return statement.executeUpdate();

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al registrar el tutor.", exception);
        }
    }

    @Override
    public boolean existsByPersonnelNumber(String personnelNumber)
            throws DataAccessException {

        try (PreparedStatement statement = connection.prepareStatement(
                        EXISTS_TUTOR_BY_PERSONNEL_NUMBER_QUERY)) {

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
    public List<Tutor> findAll() throws DataAccessException {
        return findTutors(SELECT_ALL_TUTORS_QUERY);
    }

    @Override
    public List<Tutor> findAllActive() throws DataAccessException {
        return findTutors(SELECT_ACTIVE_TUTORS_QUERY);
    }

    @Override
    public List<Tutor> search(String searchTerm) throws DataAccessException {

        List<Tutor> tutorList = new ArrayList<>();
        String searchPattern = "%" + searchTerm + "%";

        try (PreparedStatement statement =
                        connection.prepareStatement(SEARCH_TUTORS_QUERY)) {

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);
            statement.setString(3, searchPattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    tutorList.add(buildTutor(resultSet));
                }
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al buscar tutores.", exception);
        }

        if (tutorList.isEmpty()) {
            return Collections.emptyList();
        }
        return tutorList;
    }

    @Override
    public Optional<Tutor> findById(int userId) throws DataAccessException {

        Optional<Tutor> optionalTutor = Optional.empty();

        try (PreparedStatement statement =
                        connection.prepareStatement(SELECT_TUTOR_BY_ID_QUERY)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalTutor = buildOptionalTutor(resultSet);
            }

        } catch (SQLException exception) {
            throw new DataAccessException(
                    "Error al consultar el tutor seleccionado.",
                    exception);
        }

        return optionalTutor;
    }

    private List<Tutor> findTutors(String query) throws DataAccessException {
        List<Tutor> tutors = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(query);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tutors.add(buildTutor(resultSet));
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al consultar los tutores.", exception);
        }
        if (tutors.isEmpty()) {
            return Collections.emptyList();
        }
        return tutors;
    }

    private Optional<Tutor> buildOptionalTutor(ResultSet resultSet) throws SQLException {

        Optional<Tutor> optionalTutor = Optional.empty();

        if (resultSet.next()) {
            optionalTutor = Optional.of(buildTutor(resultSet));
        }

        return optionalTutor;
    }

    private Tutor buildTutor(ResultSet resultSet) throws SQLException {
        
        Tutor tutor = new Tutor();

        tutor.setUserId(resultSet.getInt("id"));
        tutor.setPersonnelNumber(resultSet.getString("numero_personal"));
        tutor.setUser(UserDAO.buildUser(resultSet));

        return tutor;
    }
}