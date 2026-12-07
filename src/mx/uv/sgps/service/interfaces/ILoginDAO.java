package mx.uv.sgps.service.interfaces;

import java.util.Optional;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.LoginCredentials;
import mx.uv.sgps.model.pojo.User;

public interface ILoginDAO {

    Optional<LoginCredentials> findByEmail(String email) throws DataAccessException;

    int updateLoginState(User user) throws DataAccessException;
}
