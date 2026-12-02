package mx.uv.sgps.service.interfaces;

import java.util.List;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.AuditLog;

/**
 *
 * @author m1ch3
 */
public interface IAuditLogDAO {
    
    int create(AuditLog auditLog) throws DataAccessException;

    List<AuditLog> findAll() throws DataAccessException;
    
}
