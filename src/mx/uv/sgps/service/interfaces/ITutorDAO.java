package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Tutor;

/**
 *
 * @author m1ch3
 */

public interface ITutorDAO {
    
    int create(Tutor tutor) throws DataAccessException;

    int existsByPersonnelNumber(String personnelNumber) throws DataAccessException;

    List<Tutor> findAll() throws DataAccessException;
    
    List<Tutor> findAllActive() throws DataAccessException;

    List<Tutor> search(String searchTerm) throws DataAccessException;

    Optional<Tutor> findById(int userId) throws DataAccessException;
    
}
