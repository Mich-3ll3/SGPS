package mx.uv.sgps.model.dataaccess;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 *
 * @author m1ch3
 */
public class DataBaseConnection {
    
    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;
    
    static {
        
        Properties properties = new Properties();
        
        try (InputStream inputStream = DataBaseConnection.class
                .getClassLoader().getResourceAsStream("database.properties")) {
            
            if (inputStream == null) {
                throw new RuntimeException (
                        "Error: No se encontró el archivo database.properties en el classpath");
            }
            
            properties.load(inputStream);
            
            URL = properties.getProperty("db.url");
            USER = properties.getProperty("db.user");
            PASSWORD = properties.getProperty("db.password");
            
        } catch (IOException exception) {
            
            throw new ExceptionInInitializerError (
                    "Error al cargar la configuración de la base de datos: " + 
                            exception.getMessage());
        }
    }
    
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
    
}