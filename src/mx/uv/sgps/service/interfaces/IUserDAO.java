package mx.uv.sgps.service.interfaces;

import java.util.List;
import java.util.Optional;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.User;
import mx.uv.sgps.model.pojo.UserRole;
import mx.uv.sgps.model.pojo.UserStatus;

/**
 *
 * @author m1ch3
 */

public interface IUserDAO {
    
    int create(User user) throws DataAccessException;

    int existsByEmail(String institutionalEmail) throws DataAccessException;

    Optional<User> findById(int id) throws DataAccessException;

    int update(User user) throws DataAccessException;
    
    int updateStatus(int id, UserStatus status) throws DataAccessException;

    List<String> findActiveEmailsByRole(UserRole role) throws DataAccessException;
    
}
