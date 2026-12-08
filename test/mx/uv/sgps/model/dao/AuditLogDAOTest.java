package mx.uv.sgps.model.dao;

import java.util.List;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class AuditLogDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidAuditReturnsOne() throws Exception {
        // Arrange
        AuditLogDAO dao = new AuditLogDAO(transaction);
        int id = createUser(UserRole.ADMINISTRADOR, UserStatus.ACTIVO);
        AuditLog audit = new AuditLog(id, "Test Sample", UserRole.ADMINISTRADOR);
        audit.setAction("REGISTRAR");
        audit.setEntity("USUARIO");
        audit.setRecordId(id);
        audit.setDetail("Test audit");

        // Act
        int result = dao.create(audit);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testFindAllWithExistingAuditIncludesRecord() throws Exception {
        // Arrange
        AuditLogDAO dao = new AuditLogDAO(transaction);
        int id = createUser(UserRole.ADMINISTRADOR, UserStatus.ACTIVO);
        AuditLog audit = new AuditLog(id, "Test Sample", UserRole.ADMINISTRADOR);
        audit.setAction("REGISTRAR");
        audit.setEntity("USUARIO");
        audit.setRecordId(id);
        audit.setDetail("Test audit");
        dao.create(audit);

        // Act
        List<AuditLog> result = dao.findAll();

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getUserId() == id));
    }
}
