package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;

/**
 *
 * @author m1ch3
 */

public interface IAreaDAO {
    
    int create(Area area) throws DataAccessException;

    int existsByCode(String code) throws DataAccessException;

    int existsByName(String name) throws DataAccessException;

    List<Area> findAll() throws DataAccessException;

    List<Area> findAllActive() throws DataAccessException;

    List<Area> search(String searchTerm) throws DataAccessException;

    Optional<Area> findById(int id) throws DataAccessException;

    Optional<Area> lockById(int id) throws DataAccessException;
    
}
