package mx.uv.sgps.model.dao;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Notification;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class NotificationDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidNotificationReturnsGeneratedId() throws Exception {
        // Arrange
        NotificationDAO dao = new NotificationDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        Notification notification = new Notification(id, "Test notice", "CONSTANCIA");
        notification.setMessage("Test notification");
        notification.setReferenceType("CONSTANCIA");

        // Act
        int result = dao.create(notification);

        // Assert
        assertTrue(result > 0);
    }

    @Test
    public void testCreateWithUnknownUserThrowsDataAccessException()
            throws Exception {
        // Arrange
        NotificationDAO dao = new NotificationDAO(transaction);
        Notification notification = new Notification(UNKNOWN_ID,
                "Test notice", "CONSTANCIA");
        notification.setMessage("Test notification");
        notification.setReferenceType("CONSTANCIA");

        // Act and Assert
        assertThrows(DataAccessException.class, () -> dao.create(notification));
    }
}
