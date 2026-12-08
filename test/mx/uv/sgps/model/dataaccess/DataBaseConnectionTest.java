package mx.uv.sgps.model.dataaccess;

import java.sql.Connection;
import java.sql.SQLException;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 *
 * @author m1ch3
 */
public class DataBaseConnectionTest {

    @Test
    public void testGetConnectionNotNull() throws SQLException {
        
        try (Connection connection = DataBaseConnection.getConnection()) {
            
            assertNotNull(connection);
        }
    }
    
    @Test
    public void testGetConnectionIsValid() throws SQLException {
        
        int timeout = 5;
        
        try (Connection connection = DataBaseConnection.getConnection()) {
            
            assertTrue(connection.isValid(timeout));
        }
    }
    
}
