package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import mx.uv.sgps.model.dao.AreaDAO;
import mx.uv.sgps.model.dao.CourseDAO;
import mx.uv.sgps.model.dao.CourseDetailsDAO;
import mx.uv.sgps.model.dao.CourseScheduleDAO;
import mx.uv.sgps.model.dao.EnrollmentDAO;
import mx.uv.sgps.model.dao.GuardDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.EnrollmentStatus;
import mx.uv.sgps.model.pojo.Guard;
import mx.uv.sgps.model.pojo.GuardDetails;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.validation.GuardValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IGuardDAO;
import mx.uv.sgps.service.manager.OperationContextManager.AuditEntry;
import mx.uv.sgps.service.manager.OperationContextManager.NoticeEntry;

/**
 *
 * @author brian
 */
public class GuardManager {

    private static final String ENTITY = "GUARDIA";
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR = "No tienes permiso para gestionar guardias.";
    private static final String UNAVAILABLE_ERROR =
            "No hay registros disponibles para asignar una guardia";
    private static final String OUT_OF_SCHEDULE_ERROR =
            "La guardia debe estar dentro del horario del curso";
    private static final String DUPLICATE_ERROR = "Registro duplicado, revisa la información";
    private static final String ATTENDANCE_ERROR = "No es posible realizar el cambio porque "
            + "invalida la asistencia o las horas ya registradas";
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public List<Area> findAreas() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireActor(transaction);
            List<Area> areas = new AreaDAO(transaction).findAllActive();

            if (actor.getRole() == UserRole.TUTOR) {
                Set<Integer> areaIds = new CourseDetailsDAO(transaction)
                        .findActiveByTutor(actor.getId()).stream()
                        .map(details -> details.getCourse().getAreaId())
                        .collect(Collectors.toSet());

                areas = areas.stream().filter(area -> areaIds.contains(area.getId()))
                        .collect(Collectors.toList());
            }

            transaction.commit();

            return areas;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<CourseDetails> findCourses(int areaId)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireActor(transaction);
            List<CourseDetails> courses =
                    new CourseDetailsDAO(transaction).findActiveByArea(areaId);

            if (actor.getRole() == UserRole.TUTOR) {
                courses = courses.stream()
                        .filter(details -> details.getCourse().getTutorId() == actor.getId())
                        .collect(Collectors.toList());
            }

            transaction.commit();

            return courses;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public GuardCourseData loadCourseData(int courseId)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireActor(transaction);
            Course course = requireActiveCourse(transaction, actor, courseId);
            List<EnrollmentDetails> students =
                    new EnrollmentDAO(transaction).findActiveDetailsByCourse(courseId);
            List<CourseSchedule> schedules =
                    new CourseScheduleDAO(transaction).findByCourseId(courseId);

            transaction.commit();

            return new GuardCourseData(course, students, schedules);
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<GuardDetails> findGuards() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireActor(transaction);
            IGuardDAO guardDAO = new GuardDAO(transaction);
            List<GuardDetails> guards;

            if (actor.getRole() == UserRole.TUTOR) {
                guards = guardDAO.findDetailsByTutor(actor.getId());
            } else {
                guards = guardDAO.findAllDetails();
            }

            transaction.commit();

            return guards;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public GuardDetails loadGuard(int guardId) throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireActor(transaction);
            GuardDetails details = new GuardDAO(transaction).findDetailsById(guardId)
                    .orElseThrow(() -> new BusinessException(UNAVAILABLE_ERROR));

            requireCourse(transaction, actor, details.getGuard().getCourseId());
            transaction.commit();

            return details;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public int registerGuard(Guard guard) throws BusinessException, ServiceException {
        validateInput(guard);

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireActor(transaction);
            EnrollmentDetails student = prepareGuard(transaction, actor, guard);

            guard.setRegisteredBy(actor.getId());

            int guardId = new GuardDAO(transaction).create(guard);

            guard.setId(guardId);
            OperationContextManager.recordAudit(transaction, actor,
                    buildAudit("REGISTRAR", guard));
            OperationContextManager.recordNotice(transaction,
                    buildNotice(student, guard, "Guardia registrada"));
            transaction.commit();

            return guardId;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void updateGuard(Guard guard) throws BusinessException, ServiceException {
        validateInput(guard);

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireActor(transaction);
            IGuardDAO guardDAO = new GuardDAO(transaction);
            GuardDetails current = guardDAO.findDetailsById(guard.getId())
                    .orElseThrow(() -> new BusinessException(UNAVAILABLE_ERROR));
            EnrollmentDetails student = prepareGuard(transaction, actor, guard);

            verifyChange(current, guard);

            if (guardDAO.update(guard) <= 0) {
                throw new DataAccessException("No se actualizó la guardia.", null);
            }

            OperationContextManager.recordAudit(transaction, actor,
                    buildAudit("MODIFICAR", guard));
            OperationContextManager.recordNotice(transaction,
                    buildNotice(student, guard, "Guardia modificada"));
            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private void validateInput(Guard guard) throws BusinessException {
        if (!GuardValidation.hasRequiredData(guard)) {
            throw new BusinessException("Completa los datos obligatorios de la guardia.");
        }
    }

    private User requireActor(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        return OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                UserRole.TUTOR, UserRole.COORDINADOR);
    }

    private Course requireCourse(DatabaseTransaction transaction, User actor, int courseId)
            throws BusinessException, DataAccessException {
        Course course = new CourseDAO(transaction).findById(courseId)
                .orElseThrow(() -> new BusinessException(UNAVAILABLE_ERROR));

        if (actor.getRole() == UserRole.TUTOR && course.getTutorId() != actor.getId()) {
            throw new BusinessException(PERMISSION_ERROR);
        }

        return course;
    }

    private Course requireActiveCourse(DatabaseTransaction transaction, User actor,
            int courseId) throws BusinessException, DataAccessException {
        Course course = requireCourse(transaction, actor, courseId);

        if (course.getStatus() != RecordStatus.ACTIVO) {
            throw new BusinessException(UNAVAILABLE_ERROR);
        }

        return course;
    }

    private EnrollmentDetails prepareGuard(DatabaseTransaction transaction, User actor,
            Guard guard) throws BusinessException, DataAccessException {
        EnrollmentDetails student = new EnrollmentDAO(transaction)
                .findDetailsById(guard.getEnrollmentId())
                .orElseThrow(() -> new BusinessException(UNAVAILABLE_ERROR));

        if (student.getEnrollment().getStatus() != EnrollmentStatus.EN_CURSO) {
            throw new BusinessException(UNAVAILABLE_ERROR);
        }

        Course course = requireActiveCourse(transaction, actor,
                student.getEnrollment().getCourseId());
        CourseSchedule block = findBlock(transaction, course, guard);

        guard.setCourseId(course.getId());
        guard.setCourseScheduleId(block.getId());

        if (new GuardDAO(transaction).countOverlapping(student.getStudentId(), guard) > 0) {
            throw new BusinessException(DUPLICATE_ERROR);
        }

        return student;
    }

    private CourseSchedule findBlock(DatabaseTransaction transaction, Course course,
            Guard guard) throws BusinessException, DataAccessException {
        if (!GuardValidation.isWithinCourseDates(guard.getDate(), course)) {
            throw new BusinessException(OUT_OF_SCHEDULE_ERROR);
        }

        Optional<CourseSchedule> block =
                new CourseScheduleDAO(transaction).findByCourseId(course.getId()).stream()
                        .filter(schedule -> GuardValidation.fitsInSchedule(guard, schedule))
                        .findFirst();

        return block.orElseThrow(() -> new BusinessException(OUT_OF_SCHEDULE_ERROR));
    }

    private void verifyChange(GuardDetails current, Guard guard) throws BusinessException {
        Guard stored = current.getGuard();

        if (stored.getCourseId() != guard.getCourseId()) {
            throw new BusinessException("No es posible cambiar la guardia a otro curso.");
        }

        boolean changed = stored.getEnrollmentId() != guard.getEnrollmentId()
                || !stored.getDate().equals(guard.getDate())
                || !stored.getStartTime().equals(guard.getStartTime())
                || !stored.getEndTime().equals(guard.getEndTime());

        if (changed && current.getAttendanceStatus() != null) {
            throw new BusinessException(ATTENDANCE_ERROR);
        }
    }

    private AuditEntry buildAudit(String action, Guard guard) {
        return new AuditEntry(action, ENTITY).record(guard.getId(),
                "Guardia del " + guard.getDate().format(DATE_FORMAT) + " de "
                + guard.getStartTime() + " a " + guard.getEndTime() + ".");
    }

    private NoticeEntry buildNotice(EnrollmentDetails student, Guard guard, String title) {
        return new NoticeEntry(student.getStudentId(), title, ENTITY)
                .reference(guard.getId(), "Guardia el " + guard.getDate().format(DATE_FORMAT)
                + " de " + guard.getStartTime() + " a " + guard.getEndTime() + ".");
    }

    public static final class GuardCourseData {

        private final Course course;
        private final List<EnrollmentDetails> students;
        private final List<CourseSchedule> schedules;

        public GuardCourseData(Course course, List<EnrollmentDetails> students,
                List<CourseSchedule> schedules) {
            this.course = course;
            this.students = students;
            this.schedules = schedules;
        }

        public Course getCourse() {
            return course;
        }

        public List<EnrollmentDetails> getStudents() {
            return students;
        }

        public List<CourseSchedule> getSchedules() {
            return schedules;
        }
    }
}
