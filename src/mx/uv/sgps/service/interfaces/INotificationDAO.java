package mx.uv.sgps.service.interfaces;

import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.Notification;

/**
 *
 * @author brian
 */
public interface INotificationDAO {

    int create(Notification notification) throws DataAccessException;
}