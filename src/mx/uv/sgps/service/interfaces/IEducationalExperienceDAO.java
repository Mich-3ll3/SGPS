package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.EducationalExperience;
import mx.uv.sgps.model.pojo.SubjectStatus;

/**
 *
 * @author brian
 */
public interface IEducationalExperienceDAO {

    int create(EducationalExperience educationalExperience) throws DataAccessException;

    Optional<EducationalExperience> findById(int id) throws DataAccessException;

    int update(EducationalExperience educationalExperience) throws DataAccessException;

    List<EducationalExperience> findAll() throws DataAccessException;

    List<EducationalExperience> findActive() throws DataAccessException;

    int updateStatus(int id, SubjectStatus status) throws DataAccessException;

    int existsByCode(String code) throws DataAccessException;
}
