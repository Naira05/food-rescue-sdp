package ProxyDP;

/**
 * Thrown by a Protection Proxy when a user lacks the required role or permission
 * to perform an operation. Extends IllegalStateException for uniform handling.
 */
public class AccessDeniedException extends IllegalStateException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
