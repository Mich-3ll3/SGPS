package mx.uv.sgps.model.dao;

import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AdministrativeStaff;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class AdministrativeStaffDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidStaffReturnsOne() throws Exception {
        // Arrange
        AdministrativeStaffDAO dao = new AdministrativeStaffDAO(transaction);
        int id = createUser(UserRole.PERSONAL_ADMINISTRATIVO, UserStatus.ACTIVO);
        AdministrativeStaff staff = new AdministrativeStaff(id, "990002");

        // Act
        int result = dao.create(staff);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testCreateWithDuplicateUserThrowsDataAccessException() throws Exception {
        // Arrange
        AdministrativeStaffDAO dao = new AdministrativeStaffDAO(transaction);
        int id = createUser(UserRole.PERSONAL_ADMINISTRATIVO, UserStatus.ACTIVO);
        AdministrativeStaff staff = new AdministrativeStaff(id, "990002");
        dao.create(staff);

        // Act and Assert
        assertThrows(DataAccessException.class, () -> dao.create(staff));
    }

    @Test
    public void testFindByIdWithCommittedStaffReturnsPersonnelNumber() throws Exception {
        // Arrange
        AdministrativeStaffDAO dao = new AdministrativeStaffDAO(transaction);
        int id = createUser(UserRole.PERSONAL_ADMINISTRATIVO, UserStatus.ACTIVO);
        AdministrativeStaff staff = new AdministrativeStaff(id, "990002");
        dao.create(staff);
        commitStaffFixture(id);
        AdministrativeStaffDAO reader = new AdministrativeStaffDAO();

        // Act
        Optional<AdministrativeStaff> result = reader.findById(id);

        // Assert
        assertEquals("990002", result.get().getPersonnelNumber());
    }

    @Test
    public void testExistsByPersonnelNumberWithCommittedStaffReturnsTrue() throws Exception {
        // Arrange
        AdministrativeStaffDAO dao = new AdministrativeStaffDAO(transaction);
        int id = createUser(UserRole.PERSONAL_ADMINISTRATIVO, UserStatus.ACTIVO);
        AdministrativeStaff staff = new AdministrativeStaff(id, "990002");
        dao.create(staff);
        commitStaffFixture(id);
        AdministrativeStaffDAO reader = new AdministrativeStaffDAO();

        // Act
        boolean result = reader.existsByPersonnelNumber("990002");

        // Assert
        assertTrue(result);
    }

    @Test
    public void testSearchWithCommittedPersonnelNumberReturnsStaff() throws Exception {
        // Arrange
        AdministrativeStaffDAO dao = new AdministrativeStaffDAO(transaction);
        int id = createUser(UserRole.PERSONAL_ADMINISTRATIVO, UserStatus.ACTIVO);
        AdministrativeStaff staff = new AdministrativeStaff(id, "990002");
        dao.create(staff);
        commitStaffFixture(id);
        AdministrativeStaffDAO reader = new AdministrativeStaffDAO();

        // Act
        List<AdministrativeStaff> result = reader.search("990002");

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getUserId() == id));
    }

    @Test
    public void testFindAllWithCommittedStaffIncludesStaff() throws Exception {
        // Arrange
        AdministrativeStaffDAO dao = new AdministrativeStaffDAO(transaction);
        int id = createUser(UserRole.PERSONAL_ADMINISTRATIVO, UserStatus.ACTIVO);
        AdministrativeStaff staff = new AdministrativeStaff(id, "990002");
        dao.create(staff);
        commitStaffFixture(id);
        AdministrativeStaffDAO reader = new AdministrativeStaffDAO();

        // Act
        List<AdministrativeStaff> result = reader.findAll();

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getUserId() == id));
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        AdministrativeStaffDAO dao = new AdministrativeStaffDAO(transaction);

        // Act
        Optional<AdministrativeStaff> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }
}
