package mx.uv.sgps.model.dao;

import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;

@Category(DaoIntegration.class)
public class AreaDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidAreaReturnsGeneratedId() throws Exception {
        // Arrange
        AreaDAO dao = new AreaDAO(transaction);
        Area area = new Area(uniqueCode(), "Test " + uniqueCode(), "Test area");

        // Act
        int result = dao.create(area);

        // Assert
        assertTrue(result > 0);
    }

    @Test
    public void testCreateWithDuplicateCodeThrowsDataAccessException() throws Exception {
        // Arrange
        AreaDAO dao = new AreaDAO(transaction);
        Area area = new Area(uniqueCode(), "Test " + uniqueCode(), "Test area");
        dao.create(area);
        Area duplicate = new Area(area.getCode(), "Different name", "Test area");

        // Act and Assert
        assertThrows(DataAccessException.class, () -> dao.create(duplicate));
    }

    @Test
    public void testExistsByCodeWithExistingAreaReturnsOne() throws Exception {
        // Arrange
        AreaDAO dao = new AreaDAO(transaction);
        Area area = new Area(uniqueCode(), "Test " + uniqueCode(), "Test area");
        dao.create(area);

        // Act
        int result = dao.existsByCode(area.getCode());

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testExistsByNameWithUnknownNameReturnsMinusOne() throws Exception {
        // Arrange
        AreaDAO dao = new AreaDAO(transaction);

        // Act
        int result = dao.existsByName(uniqueEmail());

        // Assert
        assertEquals(-1, result);
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        AreaDAO dao = new AreaDAO(transaction);

        // Act
        Optional<Area> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }

    @Test
    public void testFindByIdWithExistingAreaReturnsDefaultCapacity() throws Exception {
        // Arrange
        AreaDAO dao = new AreaDAO(transaction);
        Area area = new Area(uniqueCode(), "Test " + uniqueCode(), "Test area");
        int id = dao.create(area);

        // Act
        int result = dao.findById(id).get().getCapacity();

        // Assert
        assertEquals(20, result);
    }

    @Test
    public void testSearchWithExistingCodeReturnsArea() throws Exception {
        // Arrange
        AreaDAO dao = new AreaDAO(transaction);
        Area area = new Area(uniqueCode(), "Test " + uniqueCode(), "Test area");
        int id = dao.create(area);

        // Act
        List<Area> result = dao.search(area.getCode());

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getId() == id));
    }
}
