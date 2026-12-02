package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Certificate;

/**
 *
 * @author m1ch3
 */

public interface ICertificateDAO {
    
    List<Certificate> findAllPending() throws DataAccessException;

    List<Certificate> searchPending(String searchTerm) throws DataAccessException;

    Optional<Certificate> findById(int id) throws DataAccessException;

    int validate(Certificate certificate) throws DataAccessException;
}
