package mx.uv.sgps.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;

import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.EducationalExperience;
import mx.uv.sgps.model.pojo.SchoolPeriod;
import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.SubjectStatus;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.pojo.WeekDay;

public abstract class DaoIntegrationSupport {

    protected static final int UNKNOWN_ID = -1;
    protected static final String TEST_SCHEMA = "sgps_test";
    protected DatabaseTransaction transaction;
    private int committedStaffId;
    private String suffix;

    @Before
    public void setUp() throws Exception {
        transaction = new DatabaseTransaction();
        try {
            verifySchema(transaction.getConnection());
        } catch (SQLException exception) {
            transaction.close();
            transaction = null;
            throw exception;
        }
        suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    @After
    public void tearDown() throws Exception {
        try {
            if (transaction != null) {
                transaction.close();
            }
        } finally {
            if (committedStaffId > 0) {
                deleteCommittedStaff();
            }
        }
    }

    protected String uniqueCode() {
        return "T" + suffix;
    }

    protected String uniqueEmail() {
        return UUID.randomUUID().toString() + "@example.test";
    }

    protected User newUser(UserRole role, UserStatus status) {
        User user = new User(uniqueEmail(), role, status);
        user.setFirstName("Test");
        user.setPaternalSurname("Sample");
        user.setMaternalSurname("Record");
        return user;
    }

    protected int createUser(UserRole role, UserStatus status) throws Exception {
        return new UserDAO(transaction).create(newUser(role, status));
    }

    protected int createArea() throws Exception {
        return new AreaDAO(transaction).create(
                new Area(uniqueCode(), "Area " + suffix, "Test area"));
    }

    protected int createPeriod() throws Exception {
        return new SchoolPeriodDAO(transaction).findOrCreate("202601");
    }

    protected int createTutor() throws Exception {
        int userId = createUser(UserRole.TUTOR, UserStatus.ACTIVO);
        new TutorDAO(transaction).create(new Tutor(userId, "990001"));
        return userId;
    }

    protected Course newCourse(String nrc) throws Exception {
        EducationalExperience subject = new EducationalExperience(
                uniqueCode(), "Subject " + suffix, SubjectStatus.ACTIVA);
        subject.setDescription("Test subject");
        int subjectId = new EducationalExperienceDAO().create(
                subject, transaction.getConnection());
        Course course = new Course(nrc, subjectId, createPeriod());
        course.setAreaId(createArea());
        course.setTutorId(createTutor());
        course.setStartDate(LocalDate.of(2025, 8, 25));
        course.setEndDate(LocalDate.of(2026, 1, 25));
        course.setCapacity(10);
        return course;
    }

    protected int createCourse() throws Exception {
        return new CourseDAO(transaction).create(newCourse(uniqueCode()));
    }

    protected CourseSchedule newSchedule(int courseId) {
        CourseSchedule schedule = new CourseSchedule(courseId,
                LocalTime.of(8, 0), LocalTime.of(10, 0));
        schedule.setDayOfWeek(WeekDay.LUNES);
        return schedule;
    }

    protected int createStudent() throws Exception {
        int userId = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        new StudentDAO(transaction).create(new Student(userId,
                uniqueCode(), "Test University"));
        return userId;
    }

    protected int insertFixture(String sql, Object... parameters)
            throws SQLException {
        try (PreparedStatement statement = transaction.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParameters(statement, parameters);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("No se insertó el dato de prueba.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return 0;
    }

    protected void commitStaffFixture(int userId) throws SQLException {
        committedStaffId = userId;
        transaction.commit();
        transaction.close();
        transaction = new DatabaseTransaction();
        verifySchema(transaction.getConnection());
    }

    private void verifySchema(Connection connection) throws SQLException {
        if (!TEST_SCHEMA.equalsIgnoreCase(connection.getCatalog())) {
            throw new SQLException("Las pruebas requieren la BD sgps_test.");
        }
    }

    private void bindParameters(PreparedStatement statement, Object[] values)
            throws SQLException {
        for (int index = 0; index < values.length; index++) {
            Object value = values[index];
            if (value instanceof Integer) {
                statement.setInt(index + 1, (Integer) value);
            } else if (value instanceof String) {
                statement.setString(index + 1, (String) value);
            } else {
                throw new SQLException("Tipo de dato de prueba no admitido.");
            }
        }
    }

    private void deleteCommittedStaff() throws SQLException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            verifySchema(connection);
            connection.setAutoCommit(false);
            try {
                deleteById(connection, "DELETE FROM PERSONAL_ADMINISTRATIVO "
                        + "WHERE usuario_id = ?", committedStaffId);
                deleteById(connection, "DELETE FROM USUARIO WHERE id = ?",
                        committedStaffId);
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void deleteById(Connection connection, String sql, int id)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }
}
