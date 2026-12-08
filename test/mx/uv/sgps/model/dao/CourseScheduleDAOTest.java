package mx.uv.sgps.model.dao;

import java.util.List;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.RecordStatus;

@Category(DaoIntegration.class)
public class CourseScheduleDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidScheduleReturnsOne() throws Exception {
        // Arrange
        CourseScheduleDAO dao = new CourseScheduleDAO(transaction);
        int courseId = createCourse();
        CourseSchedule schedule = newSchedule(courseId);

        // Act
        int result = dao.create(schedule);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testFindByCourseIdWithExistingScheduleReturnsOneSchedule() throws Exception {
        // Arrange
        CourseScheduleDAO dao = new CourseScheduleDAO(transaction);
        int courseId = createCourse();
        CourseSchedule schedule = newSchedule(courseId);
        dao.create(schedule);

        // Act
        List<CourseSchedule> result = dao.findByCourseId(courseId);

        // Assert
        assertEquals(1, result.size());
    }

    @Test
    public void testFindByCourseIdWithUnknownIdReturnsEmptyList() throws Exception {
        // Arrange
        CourseScheduleDAO dao = new CourseScheduleDAO(transaction);

        // Act
        List<CourseSchedule> result = dao.findByCourseId(UNKNOWN_ID);

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    public void testFindByCourseIdWithInactiveScheduleExcludesSchedule() throws Exception {
        // Arrange
        CourseScheduleDAO dao = new CourseScheduleDAO(transaction);
        int courseId = createCourse();
        CourseSchedule schedule = newSchedule(courseId);
        dao.create(schedule);
        int id = dao.findByCourseId(courseId).get(0).getId();
        dao.updateStatus(id, RecordStatus.INACTIVO);

        // Act
        List<CourseSchedule> result = dao.findByCourseId(courseId);

        // Assert
        assertTrue(result.isEmpty());
    }
}
