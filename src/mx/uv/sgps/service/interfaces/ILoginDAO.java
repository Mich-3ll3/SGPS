package mx.uv.sgps.service.interfaces;

import java.sql.Connection;
import java.util.Optional;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.User;

public interface ILoginDAO {
    Optional<LoginCredentials> findByEmail(String email, Connection connection)
            throws DataAccessException;
    int updateLoginState(User user, Connection connection) throws DataAccessException;
}
