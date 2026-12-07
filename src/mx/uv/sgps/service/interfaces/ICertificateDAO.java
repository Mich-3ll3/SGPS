package mx.uv.sgps.service.interfaces;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Certificate;
import mx.uv.sgps.model.pojo.CertificateReviewDetails;

/**
 *
 * @author m1ch3
 */

public interface ICertificateDAO {
    
    List<Certificate> findAllPending() throws DataAccessException;

    List<Certificate> searchPending(String searchTerm) throws DataAccessException;

    Optional<Certificate> findById(int id) throws DataAccessException;
    
    Optional<Certificate> findByIdForUpdate(int id) throws DataAccessException;

    int validate(Certificate certificate) throws DataAccessException;

    List<CertificateReviewDetails> findAllPendingReviewDetails() throws DataAccessException;

    List<CertificateReviewDetails> searchPendingReviewDetails(String searchTerm) 
            throws DataAccessException;

    Optional<CertificateReviewDetails> findReviewDetailsById(int id) throws DataAccessException;
    
    boolean isEnrollmentApproved(int enrollmentId) throws DataAccessException;

    BigDecimal sumAccreditedHours(int studentId) throws DataAccessException;
}
