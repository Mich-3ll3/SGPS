package mx.uv.sgps.service.interfaces;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AccountToken;

public interface IAccountTokenDAO {
    
    int create(AccountToken token) throws DataAccessException;
    
    int consume(AccountToken token) throws DataAccessException;
    
    int invalidate(AccountToken token) throws DataAccessException;
    
    boolean hasRecentToken(AccountToken token) throws DataAccessException;
    
    int savePassword(AccountToken token, String passwordHash) throws DataAccessException;
}
