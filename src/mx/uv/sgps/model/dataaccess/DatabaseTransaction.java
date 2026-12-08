package mx.uv.sgps.model.dataaccess;

import java.sql.Connection;
import java.sql.SQLException;

/**
 *
 * @author m1ch3
 */

public final class DatabaseTransaction implements AutoCloseable {

    private final Connection connection;
    private boolean committed;

    public DatabaseTransaction() throws SQLException {
        
        connection = DataBaseConnection.getConnection();

        try {
            connection.setAutoCommit(false);
        } catch (SQLException exception) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                exception.addSuppressed(closeException);
            }

            throw exception;
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public void commit() throws SQLException {
        connection.commit();
        committed = true;
    }

    @Override
    public void close() throws SQLException {
        try (Connection resource = connection) {
            if (!committed) {
                resource.rollback();
            }
        }
    }
}