package mx.uv.sgps.model.dao;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import mx.uv.sgps.model.pojo.Certificate;
import mx.uv.sgps.model.pojo.CertificateStatus;

@Category(DaoIntegration.class)
public class CertificateDAOTest extends DaoIntegrationSupport {

    @Test
    public void testFindByIdWithPendingCertificateReturnsStatus() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        Optional<Certificate> result = dao.findById(fixture.getCertificateId());

        // Assert
        assertEquals(CertificateStatus.EN_REVISION, result.get().getStatus());
    }

    @Test
    public void testFindByIdWithUnknownIdReturnsEmpty() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);

        // Act
        Optional<Certificate> result = dao.findById(UNKNOWN_ID);

        // Assert
        assertEquals(Optional.empty(), result);
    }

    @Test
    public void testFindAllPendingWithExistingCertificateIncludesCertificate() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        List<Certificate> result = dao.findAllPending();

        // Assert
        assertTrue(result.stream().anyMatch(value -> value.getId() == fixture.getCertificateId()));
    }

    @Test
    public void testFindReviewDetailsWithAttendedGuardReturnsTwoHours() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        BigDecimal result = dao.findReviewDetailsById(fixture.getCertificateId())
                .get().getFulfilledHours();

        // Assert
        assertEquals(0, new BigDecimal("2.00").compareTo(result));
    }

    @Test
    public void testFindReviewDetailsWithAttendedGuardReturnsFullAttendance() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        BigDecimal result = dao.findReviewDetailsById(fixture.getCertificateId())
                .get().getAttendancePercentage();

        // Assert
        assertEquals(0, new BigDecimal("100.00").compareTo(result));
    }

    @Test
    public void testIsEnrollmentApprovedWithApprovedEnrollmentReturnsTrue() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        boolean result = dao.isEnrollmentApproved(fixture.getEnrollmentId());

        // Assert
        assertTrue(result);
    }

    @Test
    public void testIsEnrollmentApprovedWithFailedEnrollmentReturnsFalse() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(false);

        // Act
        boolean result = dao.isEnrollmentApproved(fixture.getEnrollmentId());

        // Assert
        assertFalse(result);
    }

    @Test
    public void testValidateWithApprovedEnrollmentPersistsApprovedStatus() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);
        Certificate certificate = fixture.decision(CertificateStatus.APROBADA);

        // Act
        dao.validate(certificate);
        CertificateStatus result = dao.findById(fixture.getCertificateId()).get().getStatus();

        // Assert
        assertEquals(CertificateStatus.APROBADA, result);
    }

    @Test
    public void testValidateWithFailedEnrollmentReturnsZero() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(false);
        Certificate certificate = fixture.decision(CertificateStatus.APROBADA);

        // Act
        int result = dao.validate(certificate);

        // Assert
        assertEquals(0, result);
    }

    @Test
    public void testValidateWithFailedEnrollmentAllowsRejection() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(false);
        Certificate certificate = fixture.decision(CertificateStatus.RECHAZADA);

        // Act
        int result = dao.validate(certificate);

        // Assert
        assertEquals(1, result);
    }

    @Test
    public void testValidateWithReviewedCertificateReturnsZero() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);
        Certificate certificate = fixture.decision(CertificateStatus.APROBADA);
        dao.validate(certificate);

        // Act
        int result = dao.validate(certificate);

        // Assert
        assertEquals(0, result);
    }

    @Test
    public void testSumAccreditedHoursWithPendingCertificateReturnsZero() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        BigDecimal result = dao.sumAccreditedHours(fixture.getStudentId());

        // Assert
        assertEquals(0, BigDecimal.ZERO.compareTo(result));
    }

    @Test
    public void testSumAccreditedHoursWithApprovedCertificateReturnsTwoHours() throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);
        dao.validate(fixture.decision(CertificateStatus.APROBADA));

        // Act
        BigDecimal result = dao.sumAccreditedHours(fixture.getStudentId());

        // Assert
        assertEquals(0, new BigDecimal("2.00").compareTo(result));
    }
    @Test
    public void testFindReviewDetailsWithFifteenGuardsReturnsThirtyHours()
            throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true, 15);

        // Act
        BigDecimal result = dao.findReviewDetailsById(fixture.getCertificateId())
                .get().getFulfilledHours();

        // Assert
        assertEquals(0, new BigDecimal("30.00").compareTo(result));
    }

    @Test
    public void testSumAccreditedHoursWithTwoApprovedCoursesReturnsFiftyHours()
            throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true, 15);
        int secondId = fixture.addSecondApprovedCourse(10);
        dao.validate(fixture.decision(CertificateStatus.APROBADA));
        dao.validate(fixture.decision(secondId, CertificateStatus.APROBADA));

        // Act
        BigDecimal result = dao.sumAccreditedHours(fixture.getStudentId());

        // Assert
        assertEquals(0, new BigDecimal("50.00").compareTo(result));
    }

    @Test
    public void testFindReviewDetailsWithFailedCourseReturnsTwentyHours()
            throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(false, 10);

        // Act
        BigDecimal result = dao.findReviewDetailsById(fixture.getCertificateId())
                .get().getFulfilledHours();

        // Assert
        assertEquals(0, new BigDecimal("20.00").compareTo(result));
    }

    @Test
    public void testSumAccreditedHoursWithRejectedCourseReturnsZero()
            throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(false, 10);
        dao.validate(fixture.decision(CertificateStatus.RECHAZADA));

        // Act
        BigDecimal result = dao.sumAccreditedHours(fixture.getStudentId());

        // Assert
        assertEquals(0, BigDecimal.ZERO.compareTo(result));
    }

    @Test
    public void testFindByIdForUpdateWithExistingCertificateReturnsId()
            throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        Optional<Certificate> result = dao.findByIdForUpdate(fixture.getCertificateId());

        // Assert
        assertEquals(fixture.getCertificateId(), result.get().getId());
    }

    @Test
    public void testSearchPendingWithExistingEnrollmentNumberReturnsCertificate()
            throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);
        CertificateFixture fixture = new CertificateFixture(this);
        fixture.create(true);

        // Act
        List<Certificate> result = dao.searchPending(uniqueCode());

        // Assert
        assertTrue(result.stream().anyMatch(value ->
                value.getId() == fixture.getCertificateId()));
    }

    @Test
    public void testSearchPendingWithUnknownTermReturnsEmptyList()
            throws Exception {
        // Arrange
        CertificateDAO dao = new CertificateDAO(transaction);

        // Act
        List<Certificate> result = dao.searchPending(uniqueEmail());

        // Assert
        assertTrue(result.isEmpty());
    }
}
