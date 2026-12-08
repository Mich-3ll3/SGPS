package mx.uv.sgps.model.dao;

import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Course;

@Category(DaoIntegration.class)
public class CourseDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidCourseReturnsGeneratedId() throws Exception {
        // Arrange
        CourseDAO dao = new CourseDAO(transaction);
        Course course = newCourse(uniqueCode());

        // Act
        int result = dao.create(course);

        // Assert
        assertTrue(result > 0);
    }

    @Test
    public void testFindByIdWithExistingCourseReturnsNrc() throws Exception {
        // Arrange
        CourseDAO dao = new CourseDAO(transaction);
        Course course = newCourse(uniqueCode());
        int id = dao.create(course);

        // Act
        Optional<Course> result = dao.findById(id);

        // Assert
        assertEquals(course.getNrc(), result.get().getNrc());
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        CourseDAO dao = new CourseDAO(transaction);

        // Act
        Optional<Course> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }

    @Test
    public void testExistsByNrcAndPeriodWithExistingCourseReturnsOne() throws Exception {
        // Arrange
        CourseDAO dao = new CourseDAO(transaction);
        Course course = newCourse(uniqueCode());
        dao.create(course);

        // Act
        int result = dao.existsByNrcAndPeriod(course.getNrc(), course.getPeriodId());

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testCreateWithDuplicateNrcThrowsDataAccessException() throws Exception {
        // Arrange
        CourseDAO dao = new CourseDAO(transaction);
        Course course = newCourse(uniqueCode());
        dao.create(course);

        // Act and Assert
        assertThrows(DataAccessException.class, () -> dao.create(course));
    }

    @Test
    public void testLockActiveDependenciesWithValidCourseReturnsOne() throws Exception {
        // Arrange
        CourseDAO dao = new CourseDAO(transaction);
        Course course = newCourse(uniqueCode());

        // Act
        int result = dao.lockActiveDependencies(course);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testFindByTutorAndDatesWithOverlappingCourseReturnsCourse() throws Exception {
        // Arrange
        CourseDAO dao = new CourseDAO(transaction);
        Course course = newCourse(uniqueCode());
        int id = dao.create(course);

        // Act
        List<Course> result = dao.findByTutorAndDates(course.getTutorId(),
                course.getStartDate(), course.getEndDate());

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getId() == id));
    }
}
