package mx.uv.sgps.model.dao;

import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class UserDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidUserReturnsGeneratedId() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);
        User user = newUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);

        // Act
        int result = dao.create(user);

        // Assert
        assertTrue(result > 0);
    }

    @Test
    public void testFindByIdWithExistingUserReturnsEmail() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);
        User user = newUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        int id = dao.create(user);

        // Act
        Optional<User> result = dao.findById(id);

        // Assert
        assertEquals(user.getInstitutionalEmail(),
                result.get().getInstitutionalEmail());
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);

        // Act
        Optional<User> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }

    @Test
    public void testExistsByEmailWithExistingEmailReturnsOne() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);
        User user = newUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        dao.create(user);

        // Act
        int result = dao.existsByEmail(user.getInstitutionalEmail());

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testExistsByEmailWithUnknownEmailReturnsMinusOne() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);
        String email = uniqueEmail();

        // Act
        int result = dao.existsByEmail(email);

        // Assert
        assertEquals(-1, result);
    }

    @Test
    public void testCreateWithDuplicateEmailThrowsDataAccessException() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);
        User user = newUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        dao.create(user);

        // Act and Assert
        assertThrows(DataAccessException.class, () -> dao.create(user));
    }

    @Test
    public void testUpdateWithExistingUserPersistsName() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);
        User user = newUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        user.setId(dao.create(user));
        user.setFirstName("Updated");

        // Act
        dao.update(user);
        String result = dao.findById(user.getId()).get().getFirstName();

        // Assert
        assertEquals("Updated", result);
    }

    @Test
    public void testUpdateStatusWithExistingUserPersistsInactive() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);

        // Act
        dao.updateStatus(id, UserStatus.INACTIVO);
        UserStatus result = dao.findById(id).get().getStatus();

        // Assert
        assertEquals(UserStatus.INACTIVO, result);
    }

    @Test
    public void testUpdateStatusWithUnknownIdReturnsZero() throws Exception {
        // Arrange
        UserDAO dao = new UserDAO(transaction);

        // Act
        int result = dao.updateStatus(UNKNOWN_ID, UserStatus.INACTIVO);

        // Assert
        assertEquals(0, result);
    }
}
