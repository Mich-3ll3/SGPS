package mx.uv.sgps.model.dao;

import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class TutorDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidTutorReturnsOne() throws Exception {
        // Arrange
        TutorDAO dao = new TutorDAO(transaction);
        int id = createUser(UserRole.TUTOR, UserStatus.ACTIVO);
        Tutor tutor = new Tutor(id, "990001");

        // Act
        int result = dao.create(tutor);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testCreateWithDuplicateTutorThrowsDataAccessException() throws Exception {
        // Arrange
        TutorDAO dao = new TutorDAO(transaction);
        int id = createUser(UserRole.TUTOR, UserStatus.ACTIVO);
        Tutor tutor = new Tutor(id, "990001");
        dao.create(tutor);

        // Act and Assert
        assertThrows(DataAccessException.class, () -> dao.create(tutor));
    }

    @Test
    public void testExistsByPersonnelNumberWithExistingTutorReturnsTrue() throws Exception {
        // Arrange
        TutorDAO dao = new TutorDAO(transaction);
        int id = createUser(UserRole.TUTOR, UserStatus.ACTIVO);
        Tutor tutor = new Tutor(id, "990001");
        dao.create(tutor);

        // Act
        boolean result = dao.existsByPersonnelNumber("990001");

        // Assert
        assertTrue(result);
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        TutorDAO dao = new TutorDAO(transaction);

        // Act
        Optional<Tutor> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }

    @Test
    public void testFindAllActiveWithInactiveTutorExcludesTutor() throws Exception {
        // Arrange
        TutorDAO dao = new TutorDAO(transaction);
        int id = createUser(UserRole.TUTOR, UserStatus.ACTIVO);
        Tutor tutor = new Tutor(id, "990001");
        dao.create(tutor);
        new UserDAO(transaction).updateStatus(id, UserStatus.INACTIVO);

        // Act
        List<Tutor> result = dao.findAllActive();

        // Assert
        assertFalse(result.stream().anyMatch(value -> value.getUserId() == id));
    }

    @Test
    public void testFindAllActiveWithActiveTutorIncludesTutor() throws Exception {
        // Arrange
        TutorDAO dao = new TutorDAO(transaction);
        int id = createUser(UserRole.TUTOR, UserStatus.ACTIVO);
        Tutor tutor = new Tutor(id, "990001");
        dao.create(tutor);

        // Act
        List<Tutor> result = dao.findAllActive();

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getUserId() == id));
    }
}
