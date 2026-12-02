package mx.uv.sgps.service.interfaces;

import java.sql.Connection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;

public interface IAccountTokenDAO {
    int create(AccountToken token, Connection connection) throws DataAccessException;
    int consume(AccountToken token, Connection connection) throws DataAccessException;
    int invalidate(AccountToken token, Connection connection) throws DataAccessException;
    boolean hasRecentToken(AccountToken token, Connection connection) throws DataAccessException;
    int savePassword(AccountToken token, String passwordHash, Connection connection)
            throws DataAccessException;
}
