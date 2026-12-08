package mx.uv.sgps.model.dao;

import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.pojo.SchoolPeriod;

@Category(DaoIntegration.class)
public class SchoolPeriodDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithNewCodeReturnsGeneratedId() throws Exception {
        // Arrange
        SchoolPeriodDAO dao = new SchoolPeriodDAO(transaction);
        SchoolPeriod period = new SchoolPeriod("202751");

        // Act
        int result = dao.create(period);

        // Assert
        assertTrue(result > 0);
    }

    @Test
    public void testFindOrCreateWithExistingCodeReturnsSameId() throws Exception {
        // Arrange
        SchoolPeriodDAO dao = new SchoolPeriodDAO(transaction);
        int id = dao.findOrCreate("202601");

        // Act
        int result = dao.findOrCreate("202601");

        // Assert
        assertEquals(id, result);
    }

    @Test
    public void testFindIdByCodeWithUnknownCodeReturnsMinusOne() throws Exception {
        // Arrange
        SchoolPeriodDAO dao = new SchoolPeriodDAO(transaction);

        // Act
        int result = dao.findIdByCode("209951");

        // Assert
        assertEquals(-1, result);
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        SchoolPeriodDAO dao = new SchoolPeriodDAO(transaction);

        // Act
        Optional<SchoolPeriod> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }
}
