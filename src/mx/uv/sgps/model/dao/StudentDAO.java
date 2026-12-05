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
import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.service.interfaces.IStudentDAO;

/**
 *
 * @author m1ch3
 */

public class StudentDAO implements IStudentDAO {

    private static final Logger LOGGER = Logger.getLogger(StudentDAO.class.getName());

    private static final int SUCCESS = 1;
    private static final int FAILURE = -1;

    private static final String INSERT_STUDENT_QUERY =
            "INSERT INTO ESTUDIANTE "
            + "(usuario_id, matricula, institucion_educativa) "
            + "VALUES (?, ?, ?)";

    private static final String EXISTS_STUDENT_BY_ENROLLMENT_NUMBER_QUERY =
            "SELECT usuario_id FROM ESTUDIANTE "
            + "WHERE matricula = ?";

    private static final String SELECT_STUDENT_QUERY =
            "SELECT u.id, u.correo_institucional, u.nombre, "
            + "u.apellido_paterno, u.apellido_materno, u.rol, "
            + "u.estado, u.intentos_fallidos, u.bloqueado_hasta, "
            + "u.fecha_registro, e.matricula, e.institucion_educativa "
            + "FROM ESTUDIANTE e "
            + "INNER JOIN USUARIO u ON e.usuario_id = u.id ";

    private static final String SELECT_ALL_STUDENTS_QUERY =
            SELECT_STUDENT_QUERY
            + "ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String SEARCH_STUDENTS_QUERY =
            SELECT_STUDENT_QUERY
            + "WHERE CONCAT_WS(' ', u.nombre, u.apellido_paterno, "
            + "u.apellido_materno) LIKE ? "
            + "OR e.matricula LIKE ? "
            + "OR u.correo_institucional LIKE ? "
            + "ORDER BY u.apellido_paterno, u.apellido_materno, u.nombre";

    private static final String SELECT_STUDENT_BY_ID_QUERY =
            SELECT_STUDENT_QUERY + "WHERE u.id = ?";

    private static final String UPDATE_STUDENT_QUERY =
            "UPDATE ESTUDIANTE SET institucion_educativa = ? "
            + "WHERE usuario_id = ?";

    @Override
    public int create(Student student) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {

            return create(student, connection);

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al registrar el estudiante.",
                    exception);

            throw new DataAccessException(
                    "Error al registrar el estudiante.", exception);
        }
    }

    public int create(Student student, Connection connection) throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(INSERT_STUDENT_QUERY)) {

            statement.setInt(1, student.getUserId());
            statement.setString(2, student.getEnrollmentNumber());
            statement.setString(3, student.getEducationalInstitution());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al registrar el estudiante.", exception);

            throw new DataAccessException(
                    "Error al registrar el estudiante.", exception);
        }

        return result;
    }

    @Override
    public int existsByEnrollmentNumber(String enrollmentNumber) throws DataAccessException {

        int result = FAILURE;

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        EXISTS_STUDENT_BY_ENROLLMENT_NUMBER_QUERY)) {

            statement.setString(1, enrollmentNumber);

            try (ResultSet resultSet = statement.executeQuery()) {
                result = resultSet.next() ? SUCCESS : FAILURE;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al verificar la matrícula.", exception);

            throw new DataAccessException(
                    "Error al verificar la matrícula.", exception);
        }

        return result;
    }

    @Override
    public List<Student> findAll() throws DataAccessException {

        List<Student> studentList = new ArrayList<>();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_ALL_STUDENTS_QUERY);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                studentList.add(buildStudent(resultSet));
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar los estudiantes.", exception);

            throw new DataAccessException(
                    "Error al consultar los estudiantes.", exception);
        }

        return studentList;
    }

    @Override
    public List<Student> search(String searchTerm) throws DataAccessException {

        List<Student> studentList = new ArrayList<>();
        String searchPattern = "%" + searchTerm + "%";

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SEARCH_STUDENTS_QUERY)) {

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);
            statement.setString(3, searchPattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    studentList.add(buildStudent(resultSet));
                }
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al buscar estudiantes.", exception);

            throw new DataAccessException(
                    "Error al buscar estudiantes.", exception);
        }

        return studentList;
    }

    @Override
    public Optional<Student> findById(int userId) throws DataAccessException {

        Optional<Student> optionalStudent = Optional.empty();

        try (Connection connection = DataBaseConnection.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(SELECT_STUDENT_BY_ID_QUERY)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                optionalStudent = buildOptionalStudent(resultSet);
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al consultar el estudiante seleccionado.",
                    exception);

            throw new DataAccessException(
                    "Error al consultar el estudiante seleccionado.",
                    exception);
        }

        return optionalStudent;
    }

    @Override
    public int update(Student student) throws DataAccessException {

        try (Connection connection = DataBaseConnection.getConnection()) {

            return update(student, connection);

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error de conexión al actualizar el estudiante.",
                    exception);

            throw new DataAccessException(
                    "Error al actualizar el estudiante.", exception);
        }
    }

    public int update(Student student, Connection connection) throws DataAccessException {

        int result = FAILURE;

        try (PreparedStatement statement =
                connection.prepareStatement(UPDATE_STUDENT_QUERY)) {

            statement.setString(1, student.getEducationalInstitution());
            statement.setInt(2, student.getUserId());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                result = SUCCESS;
            }

        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE,
                    "Error al actualizar el estudiante.", exception);

            throw new DataAccessException(
                    "Error al actualizar el estudiante.", exception);
        }

        return result;
    }

    private Optional<Student> buildOptionalStudent(ResultSet resultSet) throws SQLException {

        Optional<Student> optionalStudent = Optional.empty();

        if (resultSet.next()) {
            optionalStudent = Optional.of(buildStudent(resultSet));
        }

        return optionalStudent;
    }

    private Student buildStudent(ResultSet resultSet) throws SQLException {
        
        Student student = new Student();

        student.setUserId(resultSet.getInt("id"));
        student.setEnrollmentNumber(resultSet.getString("matricula"));
        student.setEducationalInstitution(resultSet.getString("institucion_educativa"));
        student.setUser(UserDAO.buildUser(resultSet));

        return student;
    }
}
