package mx.uv.sgps.model.dao;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.pojo.AccountToken;
import mx.uv.sgps.model.pojo.TokenPurpose;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class AccountTokenDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithActivationTokenReturnsOne() throws Exception {
        // Arrange
        AccountTokenDAO dao = new AccountTokenDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        AccountToken token = new AccountToken(id,
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                TokenPurpose.ACTIVATION);

        // Act
        int result = dao.create(token);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testConsumeWithUnusedTokenReturnsOne() throws Exception {
        // Arrange
        AccountTokenDAO dao = new AccountTokenDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        AccountToken token = new AccountToken(id,
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                TokenPurpose.ACTIVATION);
        dao.create(token);

        // Act
        int result = dao.consume(token);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testConsumeWithUsedTokenReturnsZero() throws Exception {
        // Arrange
        AccountTokenDAO dao = new AccountTokenDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        AccountToken token = new AccountToken(id,
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                TokenPurpose.ACTIVATION);
        dao.create(token);
        dao.consume(token);

        // Act
        int result = dao.consume(token);

        // Assert
        assertEquals(0, result);
    }

    @Test
    public void testHasRecentTokenWithNewTokenReturnsTrue() throws Exception {
        // Arrange
        AccountTokenDAO dao = new AccountTokenDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        AccountToken token = new AccountToken(id,
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                TokenPurpose.ACTIVATION);
        dao.create(token);

        // Act
        boolean result = dao.hasRecentToken(token);

        // Assert
        assertTrue(result);
    }

    @Test
    public void testInvalidateWithUnusedTokenReturnsOne() throws Exception {
        // Arrange
        AccountTokenDAO dao = new AccountTokenDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.PENDIENTE);
        AccountToken token = new AccountToken(id,
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                TokenPurpose.ACTIVATION);
        dao.create(token);

        // Act
        int result = dao.invalidate(token);

        // Assert
        assertEquals(1, result);
    }
}
