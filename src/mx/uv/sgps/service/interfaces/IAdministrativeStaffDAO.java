package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AdministrativeStaff;

/**
 *
 * @author m1ch3
 */

public interface IAdministrativeStaffDAO {
    
    int create(AdministrativeStaff administrativeStaff) throws DataAccessException;

    int existsByPersonnelNumber(String personnelNumber) throws DataAccessException;

    List<AdministrativeStaff> findAll() throws DataAccessException;

    List<AdministrativeStaff> search(String searchTerm) throws DataAccessException;

    Optional<AdministrativeStaff> findById(int userId) throws DataAccessException;

    int update(AdministrativeStaff administrativeStaff) throws DataAccessException;
    
}
