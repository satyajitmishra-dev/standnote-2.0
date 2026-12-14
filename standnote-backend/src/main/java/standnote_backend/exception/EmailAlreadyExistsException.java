package standnote_backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Dedicated application exception thrown when attempting to register or update an account
 * with an email address that already exists in the system.
 */
public class EmailAlreadyExistsException extends ApiException {

    public EmailAlreadyExistsException() {
        super(HttpStatus.CONFLICT, "An account with this email already exists. Please log in or use another email.");
    }

    public EmailAlreadyExistsException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}

