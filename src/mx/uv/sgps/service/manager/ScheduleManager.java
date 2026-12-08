package mx.uv.sgps.service.manager;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import mx.uv.sgps.model.dao.CourseDetailsDAO;
import mx.uv.sgps.model.dao.CourseScheduleDAO;
import mx.uv.sgps.model.dao.EnrollmentDAO;
import mx.uv.sgps.model.dao.GuardDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.GuardDetails;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.ScheduleEntry;
import mx.uv.sgps.model.pojo.SessionType;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.validation.GuardValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.utils.SchedulePdfWriter;

/**
 *
 * @author brian
 */
public class ScheduleManager {

    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR = "No tienes permiso para consultar horarios.";
    private static final String EXPORT_ERROR = "No fue posible generar el archivo PDF.";

    public List<ScheduleEntry> findSchedule() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                    UserRole.ESTUDIANTE, UserRole.TUTOR, UserRole.COORDINADOR);
            List<ScheduleEntry> entries = new ArrayList<>();

            addClasses(transaction, entries, findCourses(transaction, actor));
            addGuards(entries, findGuards(transaction, actor));
            transaction.commit();
            entries.sort(Comparator.comparing(ScheduleEntry::getDayOfWeek)
                    .thenComparing(ScheduleEntry::getStartTime));

            return entries;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<EnrollmentDetails> findEnrolledStudents(int courseId)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                    UserRole.TUTOR, UserRole.COORDINADOR);

            if (actor.getRole() == UserRole.TUTOR) {
                OperationContextManager.requireManagedCourse(transaction, actor, courseId);
            }

            List<EnrollmentDetails> students =
                    new EnrollmentDAO(transaction).findDetailsByCourse(courseId);

            transaction.commit();

            return students;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void exportSchedule(File destination) throws BusinessException, ServiceException {
        List<ScheduleEntry> entries = findSchedule();

        if (entries.isEmpty()) {
            throw new BusinessException("No hay horarios para exportar.");
        }

        List<String> lines = new ArrayList<>();

        for (ScheduleEntry entry : entries) {
            lines.add(formatEntry(entry));
        }

        try {
            SchedulePdfWriter.write(destination, "Horario SGPS", lines);
        } catch (IOException exception) {
            throw new ServiceException(EXPORT_ERROR, exception);
        }
    }

    private List<CourseDetails> findCourses(DatabaseTransaction transaction, User actor)
            throws DataAccessException {
        CourseDetailsDAO detailsDAO = new CourseDetailsDAO(transaction);

        if (actor.getRole() == UserRole.ESTUDIANTE) {
            return detailsDAO.findActiveByStudent(actor.getId());
        }

        if (actor.getRole() == UserRole.TUTOR) {
            return detailsDAO.findActiveByTutor(actor.getId());
        }

        return detailsDAO.findActive();
    }

    private List<GuardDetails> findGuards(DatabaseTransaction transaction, User actor)
            throws DataAccessException {
        GuardDAO guardDAO = new GuardDAO(transaction);

        if (actor.getRole() == UserRole.ESTUDIANTE) {
            return guardDAO.findDetailsByStudent(actor.getId());
        }

        if (actor.getRole() == UserRole.TUTOR) {
            return guardDAO.findDetailsByTutor(actor.getId());
        }

        return guardDAO.findAllDetails();
    }

    private void addClasses(DatabaseTransaction transaction, List<ScheduleEntry> entries,
            List<CourseDetails> courses) throws DataAccessException {
        CourseScheduleDAO scheduleDAO = new CourseScheduleDAO(transaction);

        for (CourseDetails details : courses) {
            for (CourseSchedule block : scheduleDAO.findByCourseId(details.getCourse().getId())) {
                if (block.getStatus() == RecordStatus.ACTIVO) {
                    entries.add(buildClassEntry(details, block));
                }
            }
        }
    }

    private ScheduleEntry buildClassEntry(CourseDetails details, CourseSchedule block) {
        ScheduleEntry entry = new ScheduleEntry();

        entry.setType(SessionType.CLASE);
        entry.setCourseId(details.getCourse().getId());
        entry.setCourseCode(details.getCourse().getNrc());
        entry.setSubjectName(details.getSubjectName());
        entry.setAreaName(details.getAreaName());
        entry.setTutorName(details.getTutorName());
        entry.setDayOfWeek(block.getDayOfWeek());
        entry.setStartTime(block.getStartTime());
        entry.setEndTime(block.getEndTime());

        return entry;
    }

    private void addGuards(List<ScheduleEntry> entries, List<GuardDetails> guards) {
        for (GuardDetails details : guards) {
            ScheduleEntry entry = new ScheduleEntry();

            entry.setType(SessionType.GUARDIA);
            entry.setCourseId(details.getGuard().getCourseId());
            entry.setCourseCode(details.getCourseCode());
            entry.setSubjectName(details.getSubjectName());
            entry.setAreaName(details.getAreaName());
            entry.setTutorName(details.getStudentName());
            entry.setDate(details.getGuard().getDate());
            entry.setDayOfWeek(GuardValidation.getWeekDay(details.getGuard().getDate()));
            entry.setStartTime(details.getGuard().getStartTime());
            entry.setEndTime(details.getGuard().getEndTime());
            entries.add(entry);
        }
    }

    private String formatEntry(ScheduleEntry entry) {
        String date = "";

        if (entry.getDate() != null) {
            date = " " + entry.getDate();
        }

        return entry.getType() + " | " + entry.getDayOfWeek() + date + " "
                + entry.getStartTime() + "-" + entry.getEndTime() + " | "
                + entry.getCourseCode() + " " + entry.getSubjectName() + " | "
                + entry.getAreaName() + " | " + entry.getTutorName();
    }
}
