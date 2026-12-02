package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Area;

/**
 *
 * @author brian
 */
public interface IAreaDAO {

    int create(Area area) throws DataAccessException;

    Optional<Area> findById(int id) throws DataAccessException;

    int update(Area area) throws DataAccessException;

    List<Area> findAll() throws DataAccessException;

    List<Area> findActive() throws DataAccessException;

    int existsByCode(String code) throws DataAccessException;
}
