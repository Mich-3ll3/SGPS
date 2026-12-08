package mx.uv.sgps.model.dao;

import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

@Category(DaoIntegration.class)
public class StudentDAOTest extends DaoIntegrationSupport {

    @Test
    public void testCreateWithValidStudentReturnsOne() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        Student student = new Student(id, uniqueCode(), "Test University");

        // Act
        int result = dao.create(student);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testCreateWithDuplicateStudentThrowsDataAccessException() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        Student student = new Student(id, uniqueCode(), "Test University");
        dao.create(student);

        // Act and Assert
        assertThrows(DataAccessException.class, () -> dao.create(student));
    }

    @Test
    public void testExistsByEnrollmentNumberWithExistingStudentReturnsTrue() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        Student student = new Student(id, uniqueCode(), "Test University");
        dao.create(student);

        // Act
        boolean result = dao.existsByEnrollmentNumber(student.getEnrollmentNumber());

        // Assert
        assertTrue(result);
    }

    @Test
    public void testExistsByEnrollmentNumberWithUnknownNumberReturnsFalse() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);

        // Act
        boolean result = dao.existsByEnrollmentNumber(uniqueCode());

        // Assert
        assertFalse(result);
    }

    @Test
    public void testFindByIdWithExistingStudentReturnsEnrollmentNumber() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        Student student = new Student(id, uniqueCode(), "Test University");
        dao.create(student);

        // Act
        Optional<Student> result = dao.findById(id);

        // Assert
        assertEquals(student.getEnrollmentNumber(),
                result.get().getEnrollmentNumber());
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);

        // Act
        Optional<Student> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }

    @Test
    public void testSearchWithExistingEnrollmentNumberReturnsStudent() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        Student student = new Student(id, uniqueCode(), "Test University");
        dao.create(student);

        // Act
        List<Student> result = dao.search(student.getEnrollmentNumber());

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getUserId() == id));
    }

    @Test
    public void testUpdateWithExistingStudentPersistsInstitution() throws Exception {
        // Arrange
        StudentDAO dao = new StudentDAO(transaction);
        int id = createUser(UserRole.ESTUDIANTE, UserStatus.ACTIVO);
        Student student = new Student(id, uniqueCode(), "Test University");
        dao.create(student);
        student.setEducationalInstitution("Updated University");

        // Act
        dao.update(student);
        String result = dao.findById(id).get().getEducationalInstitution();

        // Assert
        assertEquals("Updated University", result);
    }
}
