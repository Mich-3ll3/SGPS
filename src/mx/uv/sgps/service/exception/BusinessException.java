package mx.uv.sgps.service.exception;

/**
 *
 * @author m1ch3
 */
public class BusinessException extends Exception {
    
    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
