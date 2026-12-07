package mx.uv.sgps.service.manager;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import mx.uv.sgps.model.dao.AreaDAO;
import mx.uv.sgps.model.dao.AuditLogDAO;
import mx.uv.sgps.model.dao.CourseDAO;
import mx.uv.sgps.model.dao.CourseScheduleDAO;
import mx.uv.sgps.model.dao.EducationalExperienceDAO;
import mx.uv.sgps.model.dao.SchoolPeriodDAO;
import mx.uv.sgps.model.dao.TutorDAO;
import mx.uv.sgps.model.dao.UserDAO;
import mx.uv.sgps.model.dataaccess.DatabaseTransaction;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.AuditLog;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.EducationalExperience;
import mx.uv.sgps.model.pojo.SubjectStatus;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.validation.CourseValidation;
import mx.uv.sgps.service.exception.BusinessException;
import mx.uv.sgps.service.exception.ServiceException;
import mx.uv.sgps.service.interfaces.ICourseDAO;
import mx.uv.sgps.service.interfaces.ICourseScheduleDAO;
import mx.uv.sgps.service.interfaces.ISchoolPeriodDAO;
import mx.uv.sgps.service.interfaces.IEducationalExperienceDAO;
import mx.uv.sgps.utils.TextNormalizer;

public class CourseManager {
    private static final int SUCCESS = 1;
    private static final String DATABASE_ERROR = "Error de conexión con la base de datos";
    private static final String DUPLICATE = "Registro duplicado, revisa la información";
    private static final String PERMISSION = "No tienes permiso para gestionar cursos.";
    private final IEducationalExperienceDAO subjectDAO = new EducationalExperienceDAO();

    public List<EducationalExperience> findSubjects() throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            List<EducationalExperience> subjects = subjectDAO.findActive();
            transaction.commit();
            return subjects;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public CourseOptions loadOptions(int subjectId) throws BusinessException, ServiceException {
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            requireOperator(transaction);
            Optional<EducationalExperience> subject = subjectDAO.findById(subjectId);
            if (!subject.isPresent() || subject.get().getStatus() != SubjectStatus.ACTIVA) {
                throw new UnavailableDependencyException(true);
            }
            CourseOptions options = new CourseOptions(subject.get(),
                    new AreaDAO(transaction).findAllActive(),
                    new TutorDAO(transaction).findAllActive());
            transaction.commit();
            return options;
        } catch (SQLException | DataAccessException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    public int register(Course course, String period, List<CourseSchedule> blocks)
            throws BusinessException, ServiceException {
        validate(course, period, blocks);
        try (DatabaseTransaction transaction = new DatabaseTransaction()) {
            User actor = requireOperator(transaction);
            ICourseDAO courseDAO = new CourseDAO(transaction);
            verifyDependencies(course, courseDAO);
            ISchoolPeriodDAO periodDAO = new SchoolPeriodDAO(transaction);
            int periodId = periodDAO.findOrCreate(period);
            requireId(periodId);
            course.setPeriodId(periodId);
            if (courseDAO.existsByNrcAndPeriod(course.getNrc(), periodId) == SUCCESS) {
                throw new BusinessException(DUPLICATE);
            }
            ICourseScheduleDAO scheduleDAO = new CourseScheduleDAO(transaction);
            verifyTutorSchedule(course, blocks, transaction);
            int courseId = courseDAO.create(course);
            requireId(courseId);
            saveSchedules(blocks, scheduleDAO, courseId);
            saveAudit(transaction, actor, courseId);
            transaction.commit();
            return courseId;
        } catch (DataAccessException exception) {
            if (CourseDAO.isDuplicateKey(exception)) {
                throw new BusinessException(DUPLICATE);
            }
            throw new ServiceException(DATABASE_ERROR, exception);
        } catch (SQLException exception) {
            throw new ServiceException(DATABASE_ERROR, exception);
        }
    }

    private void validate(Course course, String period, List<CourseSchedule> blocks)
            throws BusinessException {
        if (course == null) {
            throw new BusinessException("Los datos del curso son obligatorios.");
        }
        course.setNrc(TextNormalizer.normalize(course.getNrc()).toUpperCase(Locale.ROOT));
        if (!CourseValidation.isValidCode(course.getNrc()) || course.getCapacity() <= 0
                || course.getSubjectId() <= 0 || course.getAreaId() <= 0 || course.getTutorId() <= 0) {
            throw new BusinessException("Verifica la clave del curso (1 a 15 caracteres), el cupo, el área y el tutor.");
        }
        if (!CourseValidation.isValidPeriod(period)) {
            throw new BusinessException("El periodo escolar ingresado no es válido");
        }
        if (!CourseValidation.areValidDates(course, period)) {
            throw new BusinessException("Las fechas de impartición del curso no son válidas");
        }
        if (!CourseValidation.areValidSchedules(blocks)) {
            throw new BusinessException("Verifica los horarios de impartición del curso");
        }
    }

    private void verifyDependencies(Course course, ICourseDAO dao)
            throws BusinessException, DataAccessException {
        if (!dao.lockActiveSubject(course.getSubjectId())) {
            throw new UnavailableDependencyException(true);
        }
        if (dao.lockActiveDependencies(course) != SUCCESS) {
            throw new UnavailableDependencyException(false);
        }
    }

    private void verifyTutorSchedule(Course course, List<CourseSchedule> blocks,
            DatabaseTransaction transaction) throws BusinessException, DataAccessException {
        ICourseDAO dao = new CourseDAO(transaction);
        ICourseScheduleDAO schedules = new CourseScheduleDAO(transaction);
        List<Course> existing = dao.findByTutorAndDates(course.getTutorId(),
                course.getStartDate(), course.getEndDate());
        for (int index = 0; index < existing.size(); index++) {
            Course other = existing.get(index);
            List<CourseSchedule> otherBlocks = schedules.findByCourseId(other.getId());
            for (int blockIndex = 0; blockIndex < blocks.size(); blockIndex++) {
                CourseSchedule block = blocks.get(blockIndex);
                if (CourseValidation.occursDuringBothCourses(course, other, block)) {
                    checkBlockConflict(block, other, otherBlocks);
                }
            }
        }
    }

    private void checkBlockConflict(CourseSchedule block, Course other,
            List<CourseSchedule> otherBlocks) throws BusinessException {
        for (int index = 0; index < otherBlocks.size(); index++) {
            CourseSchedule otherBlock = otherBlocks.get(index);
            if (CourseValidation.overlaps(block, otherBlock)) {
                throw new BusinessException("El tutor seleccionado presenta un conflicto de horario.\n"
                        + "Curso: " + other.getNrc() + " | " + otherBlock.getDayOfWeek()
                        + " " + otherBlock.getStartTime() + " - " + otherBlock.getEndTime());
            }
        }
    }

    private void saveSchedules(List<CourseSchedule> blocks, ICourseScheduleDAO dao,
            int courseId) throws DataAccessException {
        for (int index = 0; index < blocks.size(); index++) {
            CourseSchedule block = blocks.get(index);
            block.setCourseId(courseId);
            if (dao.create(block) != SUCCESS) {
                throw new DataAccessException("No se pudo registrar el horario.", null);
            }
        }
    }

    private void requireId(int id) throws DataAccessException {
        if (id <= 0) {
            throw new DataAccessException("No se obtuvo el identificador generado.", null);
        }
    }

    private User requireOperator(DatabaseTransaction transaction)
            throws BusinessException, DataAccessException {
        User session = UserSessionManager.getCurrentUser();
        if (session == null || session.getRole() != UserRole.PERSONAL_ADMINISTRATIVO) {
            throw new BusinessException(PERMISSION);
        }
        Optional<User> actor = new UserDAO(transaction).findById(session.getId());
        if (!actor.isPresent() || actor.get().getRole() != UserRole.PERSONAL_ADMINISTRATIVO
                || actor.get().getStatus() != UserStatus.ACTIVO) {
            throw new BusinessException(PERMISSION);
        }
        return actor.get();
    }

    private void saveAudit(DatabaseTransaction transaction, User actor, int courseId)
            throws DataAccessException {
        String name = TextNormalizer.normalize(actor.getFirstName() + " "
                + actor.getPaternalSurname() + " " + TextNormalizer.normalize(actor.getMaternalSurname()));
        AuditLog audit = new AuditLog(actor.getId(), name, actor.getRole());
        audit.setAction("REGISTRAR");
        audit.setEntity("CURSO");
        audit.setRecordId(courseId);
        audit.setDetail("Registro de curso y horarios de impartición.");
        if (new AuditLogDAO(transaction).create(audit) != SUCCESS) {
            throw new DataAccessException("No se pudo registrar la auditoría.", null);
        }
    }

    public static final class CourseOptions {
        private final EducationalExperience subject;
        private final List<Area> areas;
        private final List<Tutor> tutors;

        public CourseOptions(EducationalExperience subject, List<Area> areas, List<Tutor> tutors) {
            this.subject = subject;
            this.areas = areas;
            this.tutors = tutors;
        }
        public EducationalExperience getSubject() { return subject; }
        public List<Area> getAreas() { return areas; }
        public List<Tutor> getTutors() { return tutors; }
    }

    public static final class UnavailableDependencyException extends BusinessException {
        private final boolean subjectUnavailable;
        public UnavailableDependencyException(boolean subjectUnavailable) {
            super("El registro seleccionado ya no está disponible.");
            this.subjectUnavailable = subjectUnavailable;
        }
        public boolean isSubjectUnavailable() { return subjectUnavailable; }
    }
}
