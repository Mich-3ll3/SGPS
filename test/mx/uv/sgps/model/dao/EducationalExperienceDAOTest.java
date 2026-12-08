package mx.uv.sgps.model.dao;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.EducationalExperience;
import mx.uv.sgps.model.pojo.SubjectStatus;

@Category(DaoIntegration.class)
public class EducationalExperienceDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidSubjectReturnsGeneratedId() throws Exception {
        // Arrange
        EducationalExperienceDAO dao = new EducationalExperienceDAO();
        EducationalExperience subject = new EducationalExperience(
                uniqueCode(), "Test subject", SubjectStatus.ACTIVA);
        subject.setDescription("Test subject");

        // Act
        int result = dao.create(subject, transaction.getConnection());

        // Assert
        assertTrue(result > 0);
    }

    @Test
    public void testCreateWithDuplicateCodeThrowsDataAccessException() throws Exception {
        // Arrange
        EducationalExperienceDAO dao = new EducationalExperienceDAO();
        EducationalExperience subject = new EducationalExperience(
                uniqueCode(), "Test subject", SubjectStatus.ACTIVA);
        subject.setDescription("Test subject");
        dao.create(subject, transaction.getConnection());

        // Act and Assert
        assertThrows(DataAccessException.class,
                () -> dao.create(subject, transaction.getConnection()));
    }
}
