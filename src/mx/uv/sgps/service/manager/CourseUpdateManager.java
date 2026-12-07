package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.dao.AreaDAO;
import mx.uv.sgps.model.dao.CourseDAO;
import mx.uv.sgps.model.dao.CourseDetailsDAO;
import mx.uv.sgps.model.dao.CourseScheduleDAO;
import mx.uv.sgps.model.dao.EnrollmentDAO;
import mx.uv.sgps.model.dao.GuardDAO;
import mx.uv.sgps.model.dao.SchoolPeriodDAO;
import mx.uv.sgps.model.dao.TutorDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.EnrollmentDetails;
import mx.uv.sgps.model.pojo.RecordStatus;
import mx.uv.sgps.model.pojo.ScheduledCourse;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.validation.CourseValidation;
import mx.uv.sgps.model.validation.ScheduleValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.IAreaDAO;
import mx.uv.sgps.service.interfaces.ICourseDAO;
import mx.uv.sgps.service.manager.OperationContextManager.AuditEntry;
import mx.uv.sgps.service.interfaces.ICourseScheduleDAO;
import mx.uv.sgps.service.interfaces.IEnrollmentDAO;
import mx.uv.sgps.service.interfaces.IGuardDAO;
import mx.uv.sgps.service.interfaces.ITutorDAO;

/**
 *
 * @author brian
 */
public class CourseUpdateManager {

    private static final int SUCCESS = 1;
    private static final String ENTITY = "CURSO";
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String PERMISSION_ERROR = "No tienes permiso para gestionar cursos.";
    private static final String UNAVAILABLE_ERROR =
            "El registro seleccionado ya no está disponible.";

    public List<CourseDetails> search(String criterion, Optional<RecordStatus> status,
            int areaId)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                    UserRole.PERSONAL_ADMINISTRATIVO);

            List<CourseDetails> courses =
                    new CourseDetailsDAO(transaction).search(criterion, status, areaId);

            transaction.commit();

            return courses;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public List<Area> findActiveAreas() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                    UserRole.PERSONAL_ADMINISTRATIVO);

            List<Area> areas = new AreaDAO(transaction).findAllActive();

            transaction.commit();

            return areas;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public CourseUpdateData loadCourse(int courseId)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            OperationContextManager.requireActor(transaction, PERMISSION_ERROR,
                    UserRole.PERSONAL_ADMINISTRATIVO);

            Optional<CourseDetails> details =
                    new CourseDetailsDAO(transaction).findById(courseId);

            if (!details.isPresent()) {
                throw new BusinessException(UNAVAILABLE_ERROR);
            }

            CourseUpdateData data = buildUpdateData(transaction, details.get());

            transaction.commit();

            return data;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void updateCourse(Course course, List<CourseSchedule> blocks)
            throws BusinessException, ServiceException {
        validateInput(course, blocks);

        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = OperationContextManager.requireActor(transaction,
                    PERMISSION_ERROR, UserRole.PERSONAL_ADMINISTRATIVO);

            new CourseUpdateOperation(transaction, course, blocks).execute();
            OperationContextManager.recordAudit(transaction, actor,
                    new AuditEntry("MODIFICAR", ENTITY).record(course.getId(),
                    "Modificación de datos, horarios y tutor del curso."));
            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public void changeStatus(int courseId, RecordStatus newStatus)
            throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = OperationContextManager.requireActor(transaction,
                    PERMISSION_ERROR, UserRole.PERSONAL_ADMINISTRATIVO);
            ICourseDAO courseDAO = new CourseDAO(transaction);
            Course course = courseDAO.lockById(courseId)
                    .orElseThrow(() -> new BusinessException(UNAVAILABLE_ERROR));

            verifyStatusChange(transaction, course, newStatus);

            if (courseDAO.updateStatus(courseId, newStatus) != SUCCESS) {
                throw new DataAccessException("No se actualizó el estado del curso.", null);
            }

            OperationContextManager.recordAudit(transaction, actor,
                    new AuditEntry("MODIFICAR", ENTITY).record(courseId,
                    "Cambio de estado del curso a " + newStatus.name() + "."));
            transaction.commit();
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private void validateInput(Course course, List<CourseSchedule> blocks)
            throws BusinessException {
        if (course == null || course.getCapacity() <= 0 || course.getAreaId() <= 0
                || course.getTutorId() <= 0 || course.getStartDate() == null
                || course.getEndDate() == null) {
            throw new BusinessException(
                    "Verifica el cupo, las fechas, el área y el tutor del curso.");
        }

        if (!CourseValidation.areValidSchedules(blocks)) {
            throw new BusinessException("Verifica los horarios de impartición del curso");
        }
    }

    private CourseUpdateData buildUpdateData(DatabaseTransaction transaction,
            CourseDetails details) throws DataAccessException {
        int courseId = details.getCourse().getId();
        IAreaDAO areaDAO = new AreaDAO(transaction);
        ITutorDAO tutorDAO = new TutorDAO(transaction);
        List<Area> areas = new ArrayList<>(areaDAO.findAllActive());
        List<Tutor> tutors = new ArrayList<>(tutorDAO.findAllActive());

        if (areas.stream().noneMatch(area -> area.getId() == details.getCourse().getAreaId())) {
            areaDAO.findById(details.getCourse().getAreaId()).ifPresent(areas::add);
        }

        if (tutors.stream().noneMatch(
                tutor -> tutor.getUserId() == details.getCourse().getTutorId())) {
            tutorDAO.findById(details.getCourse().getTutorId()).ifPresent(tutors::add);
        }

        List<CourseSchedule> schedules =
                new CourseScheduleDAO(transaction).findByCourseId(courseId);

        return new CourseUpdateData(details, schedules).withCatalogs(areas, tutors);
    }

    private void verifyStatusChange(DatabaseTransaction transaction, Course course,
            RecordStatus newStatus) throws BusinessException, DataAccessException {
        if (course.getStatus() == newStatus) {
            throw new BusinessException("El curso ya se encuentra en el estado seleccionado.");
        }

        if (newStatus == RecordStatus.ACTIVO) {
            if (new CourseDAO(transaction).lockActiveDependencies(course) != SUCCESS) {
                throw new BusinessException(UNAVAILABLE_ERROR);
            }

            return;
        }

        if (new EnrollmentDAO(transaction).countActiveByCourse(course.getId()) > 0) {
            String name = new CourseDetailsDAO(transaction).findById(course.getId())
                    .map(CourseDetails::getSubjectName).orElse(course.getNrc());

            throw new BusinessException("No es posible desactivar el curso " + name
                    + " porque cuenta con estudiantes inscritos");
        }
    }

    public static final class CourseUpdateData {

        private final CourseDetails details;
        private final List<CourseSchedule> schedules;
        private List<Area> areas = new ArrayList<>();
        private List<Tutor> tutors = new ArrayList<>();

        public CourseUpdateData(CourseDetails details, List<CourseSchedule> schedules) {
            this.details = details;
            this.schedules = schedules;
        }

        public CourseUpdateData withCatalogs(List<Area> areas, List<Tutor> tutors) {
            this.areas = areas;
            this.tutors = tutors;

            return this;
        }

        public CourseDetails getDetails() {
            return details;
        }

        public List<CourseSchedule> getSchedules() {
            return schedules;
        }

        public List<Area> getAreas() {
            return areas;
        }

        public List<Tutor> getTutors() {
            return tutors;
        }
    }

    private static final class CourseUpdateOperation {

        private static final String STUDENT_CONFLICT_ERROR =
                "El cambio de horario o de fechas afecta a estudiantes inscritos "
                + "o a guardias registradas";

        private final DatabaseTransaction transaction;
        private final Course course;
        private final List<CourseSchedule> blocks;
        private final ICourseDAO courseDAO;
        private final ICourseScheduleDAO scheduleDAO;
        private final IEnrollmentDAO enrollmentDAO;
        private final IGuardDAO guardDAO;
        private Course stored;

        private CourseUpdateOperation(DatabaseTransaction transaction, Course course,
                List<CourseSchedule> blocks) {
            this.transaction = transaction;
            this.course = course;
            this.blocks = blocks;
            courseDAO = new CourseDAO(transaction);
            scheduleDAO = new CourseScheduleDAO(transaction);
            enrollmentDAO = new EnrollmentDAO(transaction);
            guardDAO = new GuardDAO(transaction);
        }

        private void execute() throws BusinessException, DataAccessException {
            stored = courseDAO.lockById(course.getId())
                    .orElseThrow(() -> new BusinessException(UNAVAILABLE_ERROR));

            verifyDates();
            verifyCapacity();
            verifyActiveDependencies();
            verifyTutorSchedule();
            verifyStudentSchedules();
            verifyGuards();
            persist();
        }

        private void verifyDates() throws BusinessException, DataAccessException {
            String periodCode = new SchoolPeriodDAO(transaction)
                    .findById(stored.getPeriodId())
                    .orElseThrow(() -> new BusinessException(UNAVAILABLE_ERROR))
                    .getCode();

            if (!CourseValidation.areValidDates(course, periodCode)) {
                throw new BusinessException(
                        "Las fechas de impartición del curso no son válidas");
            }
        }

        private void verifyCapacity() throws BusinessException, DataAccessException {
            if (course.getCapacity() < enrollmentDAO.countActiveByCourse(stored.getId())) {
                throw new BusinessException(
                        "El cupo no puede ser menor al número de estudiantes inscritos");
            }

            boolean areaChanged = course.getAreaId() != stored.getAreaId();

            if (areaChanged && !enrollmentDAO.findByCourse(stored.getId()).isEmpty()) {
                throw new BusinessException("No es posible cambiar el área de un curso "
                        + "que cuenta con inscripciones.");
            }
        }

        private void verifyActiveDependencies() throws BusinessException, DataAccessException {
            Course candidate = new Course();

            candidate.setAreaId(course.getAreaId());
            candidate.setTutorId(course.getTutorId());
            candidate.setSubjectId(stored.getSubjectId());

            if (courseDAO.lockActiveDependencies(candidate) != SUCCESS) {
                throw new BusinessException(UNAVAILABLE_ERROR);
            }
        }

        private void verifyTutorSchedule() throws BusinessException, DataAccessException {
            ScheduledCourse candidate = buildCandidate();
            List<Course> others = courseDAO.findByTutorAndDates(
                    course.getTutorId(), course.getStartDate(), course.getEndDate());

            for (Course other : others) {
                if (other.getId() == stored.getId()) {
                    continue;
                }

                ScheduledCourse scheduled = new ScheduledCourse();

                scheduled.setCourse(other);
                scheduled.setSchedules(scheduleDAO.findByCourseId(other.getId()));
                throwIfConflict(candidate, scheduled);
            }
        }

        private void throwIfConflict(ScheduledCourse candidate, ScheduledCourse other)
                throws BusinessException {
            Optional<CourseSchedule> conflict =
                    ScheduleValidation.findConflictingBlock(candidate, other);

            if (conflict.isPresent()) {
                throw new BusinessException(
                        "El tutor seleccionado presenta un conflicto de horario.\n"
                        + "Curso: " + other.getCourse().getNrc() + " | "
                        + conflict.get().getDayOfWeek() + " "
                        + conflict.get().getStartTime() + " - "
                        + conflict.get().getEndTime());
            }
        }

        private void verifyStudentSchedules() throws BusinessException, DataAccessException {
            ScheduledCourse candidate = buildCandidate();
            List<EnrollmentDetails> students =
                    enrollmentDAO.findActiveDetailsByCourse(stored.getId());

            for (EnrollmentDetails student : students) {
                for (Course other : courseDAO.findEnrolledByStudent(student.getStudentId())) {
                    verifyStudentConflict(candidate, other);
                }
            }
        }

        private void verifyStudentConflict(ScheduledCourse candidate, Course other)
                throws BusinessException, DataAccessException {
            if (other.getId() == stored.getId()) {
                return;
            }

            ScheduledCourse scheduled = new ScheduledCourse();

            scheduled.setCourse(other);
            scheduled.setSchedules(scheduleDAO.findByCourseId(other.getId()));

            if (ScheduleValidation.findConflictingBlock(candidate, scheduled).isPresent()) {
                throw new BusinessException(STUDENT_CONFLICT_ERROR);
            }
        }

        private void verifyGuards() throws BusinessException, DataAccessException {
            int outside = guardDAO.countOutsideDates(
                    stored.getId(), course.getStartDate(), course.getEndDate());

            if (outside > 0) {
                throw new BusinessException(STUDENT_CONFLICT_ERROR);
            }

            for (CourseSchedule current : scheduleDAO.findByCourseId(stored.getId())) {
                boolean retained = findMatching(blocks, current).isPresent();

                if (!retained && guardDAO.countByCourseSchedule(current.getId()) > 0) {
                    throw new BusinessException(STUDENT_CONFLICT_ERROR);
                }
            }
        }

        private void persist() throws DataAccessException {
            stored.setCapacity(course.getCapacity());
            stored.setStartDate(course.getStartDate());
            stored.setEndDate(course.getEndDate());
            stored.setAreaId(course.getAreaId());
            stored.setTutorId(course.getTutorId());

            if (courseDAO.update(stored) != SUCCESS) {
                throw new DataAccessException("No se actualizó el curso.", null);
            }

            replaceSchedules();
        }

        private void replaceSchedules() throws DataAccessException {
            List<CourseSchedule> existing = scheduleDAO.findAllByCourseId(stored.getId());

            for (CourseSchedule block : blocks) {
                saveBlock(block, findMatching(existing, block));
            }

            for (CourseSchedule current : existing) {
                boolean retained = findMatching(blocks, current).isPresent();

                if (current.getStatus() == RecordStatus.ACTIVO && !retained) {
                    scheduleDAO.updateStatus(current.getId(), RecordStatus.INACTIVO);
                }
            }
        }

        private void saveBlock(CourseSchedule block, Optional<CourseSchedule> existing)
                throws DataAccessException {
            if (!existing.isPresent()) {
                block.setCourseId(stored.getId());

                if (scheduleDAO.create(block) != SUCCESS) {
                    throw new DataAccessException("No se pudo registrar el horario.", null);
                }
            } else if (existing.get().getStatus() == RecordStatus.INACTIVO) {
                scheduleDAO.updateStatus(existing.get().getId(), RecordStatus.ACTIVO);
            }
        }

        private Optional<CourseSchedule> findMatching(List<CourseSchedule> candidates,
                CourseSchedule block) {
            for (CourseSchedule candidate : candidates) {
                if (candidate.getDayOfWeek() == block.getDayOfWeek()
                        && candidate.getStartTime().equals(block.getStartTime())
                        && candidate.getEndTime().equals(block.getEndTime())) {
                    return Optional.of(candidate);
                }
            }

            return Optional.empty();
        }

        private ScheduledCourse buildCandidate() {
            Course candidate = new Course();

            candidate.setId(stored.getId());
            candidate.setStartDate(course.getStartDate());
            candidate.setEndDate(course.getEndDate());

            ScheduledCourse scheduled = new ScheduledCourse();

            scheduled.setCourse(candidate);
            scheduled.setSchedules(blocks);

            return scheduled;
        }
    }
}
