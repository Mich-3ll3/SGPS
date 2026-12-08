package mx.uv.sgps.service.interfaces;

import java.util.Optional;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.ActivationToken;

/**
 *
 * @author m1ch3
 */

public interface IActivationTokenDAO {
    
    int create(ActivationToken activationToken) throws DataAccessException;

    Optional<ActivationToken> findByTokenHash(String tokenHash) throws DataAccessException;

    int markAsUsed(int tokenId) throws DataAccessException;

    int invalidateTokensByUserId(int userId) throws DataAccessException;
}
