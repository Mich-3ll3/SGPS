package mx.uv.sgps.model.dao;

import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;

import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class LoginDAOTest extends DaoIntegrationSupport {

    @Test
    public void testFindByEmailWithUnknownEmailReturnsEmpty() throws Exception {
        // Arrange
        LoginDAO dao = new LoginDAO(transaction);

        // Act
        Optional<LoginCredentials> result = dao.findByEmail(uniqueEmail());

        // Assert
        assertEquals(Optional.empty(), result);
    }

    @Test
    public void testFindByEmailWithExistingUserReturnsId() throws Exception {
        // Arrange
        LoginDAO dao = new LoginDAO(transaction);
        User user = newUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        int id = new UserDAO(transaction).create(user);

        // Act
        Optional<LoginCredentials> result = dao.findByEmail(user.getInstitutionalEmail());

        // Assert
        assertEquals(id, result.get().getUser().getId());
    }

    @Test
    public void testUpdateLoginStateWithFailedAttemptPersistsCount() throws Exception {
        // Arrange
        LoginDAO dao = new LoginDAO(transaction);
        User user = newUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        user.setId(new UserDAO(transaction).create(user));
        user.setFailedAttempts(1);

        // Act
        dao.updateLoginState(user);
        int result = dao.findByEmail(user.getInstitutionalEmail()).get()
                .getUser().getFailedAttempts();

        // Assert
        assertEquals(1, result);
    }
}
