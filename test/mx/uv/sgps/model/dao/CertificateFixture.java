package mx.uv.sgps.model.dao;

import java.time.LocalDate;

import mx.uv.sgps.model.pojo.Certificate;
import mx.uv.sgps.model.pojo.CertificateStatus;
import mx.uv.sgps.model.pojo.Course;
import mx.uv.sgps.model.pojo.CourseSchedule;
import mx.uv.sgps.model.pojo.EducationalExperience;
import mx.uv.sgps.model.pojo.SubjectStatus;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;
import mx.uv.sgps.model.pojo.WeekDay;

final class CertificateFixture {

    private final DaoIntegrationSupport support;
    private int studentId;
    private int enrollmentId;
    private int certificateId;
    private int reviewerId;
    private int assignmentId;
    private Course course;

    CertificateFixture(DaoIntegrationSupport support) {
        this.support = support;
    }

    void create(boolean approved) throws Exception {
        create(approved, 1);
    }

    void create(boolean approved, int guardCount) throws Exception {
        studentId = support.createStudent();
        reviewerId = support.createUser(UserRole.COORDINADOR, UserStatus.ACTIVO);
        course = support.newCourse(support.uniqueCode());
        course.setId(new CourseDAO(support.transaction).create(course));
        assignmentId = support.insertFixture("INSERT INTO ASIGNACION_AREA "
                + "(estudiante_id, area_id, asignado_por, comentario_asignacion) "
                + "VALUES (?, ?, ?, 'Test assignment')",
                studentId, course.getAreaId(), reviewerId);
        enrollmentId = createEnrollment(course, approved);
        addGuards(course, enrollmentId, guardCount);
        certificateId = createCertificate(enrollmentId);
    }

    int addSecondApprovedCourse(int guardCount) throws Exception {
        EducationalExperience subject = new EducationalExperience(
                support.uniqueCode() + "B", "Second test subject",
                SubjectStatus.ACTIVA);
        subject.setDescription("Test subject");
        int subjectId = new EducationalExperienceDAO().create(subject,
                support.transaction.getConnection());
        Course second = new Course(support.uniqueCode() + "B", subjectId,
                course.getPeriodId());
        second.setAreaId(course.getAreaId());
        second.setTutorId(course.getTutorId());
        second.setStartDate(course.getStartDate());
        second.setEndDate(course.getEndDate());
        second.setCapacity(10);
        second.setId(new CourseDAO(support.transaction).create(second));
        int secondEnrollmentId = createEnrollment(second, true);
        addGuards(second, secondEnrollmentId, guardCount);
        return createCertificate(secondEnrollmentId);
    }

    int getStudentId() {
        return studentId;
    }

    int getEnrollmentId() {
        return enrollmentId;
    }

    int getCertificateId() {
        return certificateId;
    }

    Certificate decision(CertificateStatus status) {
        return decision(certificateId, status);
    }

    Certificate decision(int id, CertificateStatus status) {
        Certificate certificate = new Certificate();
        certificate.setId(id);
        certificate.setStatus(status);
        certificate.setReviewerId(reviewerId);
        certificate.setReviewComment("Dictamen de prueba");
        return certificate;
    }

    private int createEnrollment(Course selected, boolean approved)
            throws Exception {
        String status = "NO_APROBADO";
        int grade = 5;
        if (approved) {
            status = "APROBADO";
            grade = 9;
        }
        return support.insertFixture("INSERT INTO INSCRIPCION "
                + "(asignacion_area_id, curso_id, area_id, tipo_inscripcion, "
                + "estado, calificacion, calificado_por, fecha_calificacion, "
                + "comentario_calificacion) VALUES (?, ?, ?, 'PRIMERA_VEZ', "
                + "?, ?, ?, CURRENT_TIMESTAMP, 'Test grade')",
                assignmentId, selected.getId(), selected.getAreaId(),
                status, grade, selected.getTutorId());
    }

    private void addGuards(Course selected, int selectedEnrollmentId, int count)
            throws Exception {
        CourseSchedule schedule = support.newSchedule(selected.getId());
        LocalDate date = selected.getStartDate();
        if (selected.getId() != course.getId()) {
            schedule.setDayOfWeek(WeekDay.MARTES);
            date = date.plusDays(1);
        }
        CourseScheduleDAO dao = new CourseScheduleDAO(support.transaction);
        dao.create(schedule);
        int scheduleId = dao.findByCourseId(selected.getId()).get(0).getId();
        for (int index = 0; index < count; index++) {
            int guardId = support.insertFixture("INSERT INTO GUARDIA "
                    + "(inscripcion_id, horario_curso_id, curso_id, fecha, "
                    + "hora_inicio, hora_fin, registrado_por) "
                    + "VALUES (?, ?, ?, ?, '08:00:00', '10:00:00', ?)",
                    selectedEnrollmentId, scheduleId, selected.getId(),
                    date.plusWeeks(index).toString(), reviewerId);
            support.insertFixture("INSERT INTO ASISTENCIA "
                    + "(guardia_id, estado, registrado_por) "
                    + "VALUES (?, 'ASISTIO', ?)", guardId, reviewerId);
        }
    }

    private int createCertificate(int selectedEnrollmentId) throws Exception {
        return support.insertFixture("INSERT INTO CONSTANCIA "
                + "(inscripcion_id, ruta_archivo, fecha_subida, comentario_estudiante, estado) "
                + "VALUES (?, ?, CURRENT_TIMESTAMP, 'Test certificate', 'EN_REVISION')",
                selectedEnrollmentId, "test/certificate.pdf");
    }
}
