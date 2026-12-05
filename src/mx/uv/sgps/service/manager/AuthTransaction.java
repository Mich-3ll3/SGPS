package mx.uv.sgps.service.manager;

import java.sql.Connection;
import java.sql.SQLException;
import mx.uv.sgps.model.dataaccess.DataBaseConnection;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.service.exception.BusinessException;

final class AuthTransaction {
    interface Work<T> {
        T execute(Connection connection) throws BusinessException, DataAccessException;
    }

    private AuthTransaction() {
    }

    static <T> T execute(Work<T> work) throws BusinessException, DataAccessException {
        try (Connection connection = DataBaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (BusinessException | DataAccessException | SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        } catch (SQLException exception) {
            throw new DataAccessException("Error al procesar la transacción.", exception);
        }
    }
}
