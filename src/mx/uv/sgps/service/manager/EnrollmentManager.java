package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

import mx.uv.sgps.model.dao.AreaAssignmentDAO;
import mx.uv.sgps.model.dao.AreaDAO;
import mx.uv.sgps.model.dao.CourseDAO;
import mx.uv.sgps.model.dao.CourseDetailsDAO;
import mx.uv.sgps.model.dao.CourseScheduleDAO;
import mx.uv.sgps.model.dao.EnrollmentDAO;
import mx.uv.sgps.model.dao.StudentDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.AreaAssignment;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.Enrollment;
import mx.uv.sgps.model.pojo.EnrollmentStatus;
import mx.uv.sgps.model.pojo.EnrollmentType;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.ScheduledCourse;
import mx.uv.sgps.model.pojo.Student;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.validation.ScheduleValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAreaAssignmentDAO;
import mx.uv.sgps.service.interfaces.ICourseDAO;
import mx.uv.sgps.service.interfaces.ICourseDetailsDAO;
import mx.uv.sgps.service.interfaces.ICourseScheduleDAO;
import mx.uv.sgps.service.interfaces.IEnrollmentDAO;

/**
 *
 * @author brian
 */
public class EnrollmentManager {

    private static final String ENTITY = "INSCRIPCION";
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR = "No tienes permiso para inscribir cursos.";
    private static final String NO_AREA_ERROR = "Aún no cuentas con un área asignada.";
    private static final String INACTIVE_ERROR =
            "No es posible realizar inscripciones en cursos o áreas inactivos";

    public CourseOfferData loadOffer() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireStudent(transaction);
            AreaAssignment assignment = requireAssignment(transaction, actor);
            Area area = requireActiveArea(transaction, assignment);
            Student student = new StudentDAO(transaction).findById(actor.getId())
                    .orElseThrow(() -> new BusinessException(PERMISSION_ERROR));
            List<CourseOffer> offers = buildOffers(transaction, assignment);

            transaction.commit();

            return new CourseOfferData(student, area, offers);
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void enroll(List<Integer> courseIds) throws BusinessException, ServiceException {
        if (courseIds == null || courseIds.isEmpty()) {
            throw new BusinessException("Selecciona al menos un curso para inscribirte.");
        }

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireStudent(transaction);
            AreaAssignment assignment = requireAssignment(transaction, actor);

            requireActiveArea(transaction, assignment);

            EnrollmentOperation operation =
                    new EnrollmentOperation(transaction, actor, assignment);

            operation.execute(new TreeSet<>(courseIds));
            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private User requireStudent(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        return OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                UserRole.ESTUDIANTE);
    }

    private AreaAssignment requireAssignment(DatabaseTransaction transaction, User actor)
            throws BusinessException, DataAccessException {
        IAreaAssignmentDAO assignmentDAO = new AreaAssignmentDAO(transaction);

        return assignmentDAO.lockCurrentByStudent(actor.getId())
                .orElseThrow(() -> new BusinessException(NO_AREA_ERROR));
    }

    private Area requireActiveArea(DatabaseTransaction transaction,
            AreaAssignment assignment) throws BusinessException, DataAccessException {
        Area area = new AreaDAO(transaction).findById(assignment.getAreaId())
                .orElseThrow(() -> new BusinessException(INACTIVE_ERROR));

        if (area.getStatus() != RecordStatus.ACTIVO) {
            throw new BusinessException(INACTIVE_ERROR);
        }

        return area;
    }

    private List<CourseOffer> buildOffers(DatabaseTransaction transaction,
            AreaAssignment assignment) throws DataAccessException {
        ICourseScheduleDAO scheduleDAO = new CourseScheduleDAO(transaction);
        IEnrollmentDAO enrollmentDAO = new EnrollmentDAO(transaction);
        List<CourseOffer> offers = new ArrayList<>();

        for (CourseDetails details :
                new CourseDetailsDAO(transaction).findActiveByArea(assignment.getAreaId())) {
            int courseId = details.getCourse().getId();
            boolean enrolled = enrollmentDAO.countByStudentAndCourse(
                    assignment.getStudentId(), courseId) > 0;

            offers.add(new CourseOffer(details, scheduleDAO.findByCourseId(courseId),
                    enrolled));
        }

        return offers;
    }

    public static final class CourseOfferData {

        private final Student student;
        private final Area area;
        private final List<CourseOffer> offers;

        public CourseOfferData(Student student, Area area, List<CourseOffer> offers) {
            this.student = student;
            this.area = area;
            this.offers = offers;
        }

        public Student getStudent() {
            return student;
        }

        public Area getArea() {
            return area;
        }

        public List<CourseOffer> getOffers() {
            return offers;
        }
    }

    public static final class CourseOffer {

        private final CourseDetails details;
        private final List<CourseSchedule> schedules;
        private final boolean enrolled;

        public CourseOffer(CourseDetails details, List<CourseSchedule> schedules,
                boolean enrolled) {
            this.details = details;
            this.schedules = schedules;
            this.enrolled = enrolled;
        }

        public CourseDetails getDetails() {
            return details;
        }

        public List<CourseSchedule> getSchedules() {
            return schedules;
        }

        public boolean isEnrolled() {
            return enrolled;
        }
    }

    private static final class EnrollmentOperation {

        private static final int MAXIMUM_COURSES_PER_PERIOD = 3;

        private final DatabaseTransaction transaction;
        private final User actor;
        private final AreaAssignment assignment;
        private final ICourseDAO courseDAO;
        private final ICourseDetailsDAO detailsDAO;
        private final ICourseScheduleDAO scheduleDAO;
        private final IEnrollmentDAO enrollmentDAO;
        private final List<CourseDetails> selected = new ArrayList<>();

        private EnrollmentOperation(DatabaseTransaction transaction, User actor,
                AreaAssignment assignment) {
            this.transaction = transaction;
            this.actor = actor;
            this.assignment = assignment;
            courseDAO = new CourseDAO(transaction);
            detailsDAO = new CourseDetailsDAO(transaction);
            scheduleDAO = new CourseScheduleDAO(transaction);
            enrollmentDAO = new EnrollmentDAO(transaction);
        }

        private void execute(Iterable<Integer> courseIds)
                throws BusinessException, DataAccessException {
            loadSelected(courseIds);
            verifyHistory();
            verifyPeriodLimit();
            verifySchedules();
            verifyCapacity();
            saveEnrollments();
        }

        private void loadSelected(Iterable<Integer> courseIds)
                throws BusinessException, DataAccessException {
            for (Integer courseId : courseIds) {
                Course course = courseDAO.lockById(courseId)
                        .orElseThrow(() -> new BusinessException(INACTIVE_ERROR));

                if (course.getStatus() != RecordStatus.ACTIVO
                        || course.getAreaId() != assignment.getAreaId()) {
                    throw new BusinessException(INACTIVE_ERROR);
                }

                selected.add(detailsDAO.findById(courseId)
                        .orElseThrow(() -> new BusinessException(INACTIVE_ERROR)));
            }
        }

        private void verifyHistory() throws BusinessException, DataAccessException {
            for (CourseDetails details : selected) {
                int studentId = assignment.getStudentId();

                if (enrollmentDAO.countByStudentAndCourse(
                        studentId, details.getCourse().getId()) > 0) {
                    throw new BusinessException("Ya te encuentras inscrito en el curso "
                            + details.getSubjectName() + " en el periodo escolar actual");
                }

                int subjectId = details.getCourse().getSubjectId();

                if (enrollmentDAO.countApprovedAttempts(studentId, subjectId) > 0) {
                    throw new BusinessException(
                            "No es posible reinscribirse en un curso aprobado");
                }
            }
        }

        private void verifyPeriodLimit() throws BusinessException, DataAccessException {
            Map<Integer, Integer> totals = new HashMap<>();

            for (CourseDetails details : selected) {
                int periodId = details.getCourse().getPeriodId();
                int current = totals.getOrDefault(periodId, 0);

                if (current == 0) {
                    current = enrollmentDAO.countByStudentAndPeriod(
                            assignment.getStudentId(), periodId);
                }

                totals.put(periodId, current + 1);

                if (current + 1 > MAXIMUM_COURSES_PER_PERIOD) {
                    throw new BusinessException(
                            "No es posible inscribirse en más de tres cursos por periodo escolar");
                }
            }
        }

        private void verifySchedules() throws BusinessException, DataAccessException {
            List<ScheduledCourse> candidates = new ArrayList<>();

            for (CourseDetails details : selected) {
                candidates.add(toScheduled(details.getCourse()));
            }

            List<ScheduledCourse> enrolled = new ArrayList<>();

            for (Course course : courseDAO.findEnrolledByStudent(assignment.getStudentId())) {
                enrolled.add(toScheduled(course));
            }

            for (int index = 0; index < candidates.size(); index++) {
                verifyAgainst(candidates.get(index), candidates.subList(index + 1,
                        candidates.size()));
                verifyAgainst(candidates.get(index), enrolled);
            }
        }

        private void verifyAgainst(ScheduledCourse candidate, List<ScheduledCourse> others)
                throws BusinessException {
            for (ScheduledCourse other : others) {
                Optional<CourseSchedule> conflict =
                        ScheduleValidation.findConflictingBlock(candidate, other);

                if (conflict.isPresent()) {
                    throw new BusinessException(
                            "Los cursos seleccionados presentan un conflicto de horario\n"
                            + "Curso: " + other.getCourse().getNrc() + " | "
                            + conflict.get().getDayOfWeek() + " "
                            + conflict.get().getStartTime() + " - "
                            + conflict.get().getEndTime());
                }
            }
        }

        private ScheduledCourse toScheduled(Course course) throws DataAccessException {
            ScheduledCourse scheduled = new ScheduledCourse();

            scheduled.setCourse(course);
            scheduled.setSchedules(scheduleDAO.findByCourseId(course.getId()));

            return scheduled;
        }

        private void verifyCapacity() throws BusinessException, DataAccessException {
            for (CourseDetails details : selected) {
                int enrolled = enrollmentDAO.countActiveByCourse(details.getCourse().getId());

                if (enrolled >= details.getCourse().getCapacity()) {
                    throw new BusinessException(
                            "El curso " + details.getSubjectName() + " alcanzó su cupo máximo");
                }
            }
        }

        private void saveEnrollments() throws DataAccessException {
            for (CourseDetails details : selected) {
                Enrollment enrollment = new Enrollment(assignment.getId(),
                        details.getCourse().getId(), assignment.getAreaId());

                enrollment.setStatus(EnrollmentStatus.EN_CURSO);
                enrollment.setType(resolveType(details));

                int enrollmentId = enrollmentDAO.create(enrollment);

                saveAudit(enrollmentId, details);
            }
        }

        private EnrollmentType resolveType(CourseDetails details)
                throws DataAccessException {
            int attempts = enrollmentDAO.countAttempts(assignment.getStudentId(),
                    details.getCourse().getSubjectId());

            if (attempts > 0) {
                return EnrollmentType.REINSCRIPCION;
            }

            return EnrollmentType.PRIMERA_VEZ;
        }

        private void saveAudit(int enrollmentId, CourseDetails details)
                throws DataAccessException {
            AuditLog audit = OperationContextManager.createAudit(actor, "INSCRIBIR", ENTITY);

            audit.setRecordId(enrollmentId);
            audit.setDetail("Inscripción al curso " + details.getCourse().getNrc() + ".");
            OperationContextManager.saveAudit(transaction, audit);
        }
    }
}
