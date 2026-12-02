package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.SchoolPeriod;

public interface ISchoolPeriodDAO {

    int create(SchoolPeriod schoolPeriod) throws DataAccessException;

    Optional<SchoolPeriod> findById(int id) throws DataAccessException;

    List<SchoolPeriod> findAll() throws DataAccessException;

    int findOrCreate(String code) throws DataAccessException;

    int findIdByCode(String code) throws DataAccessException;
}
