package standnote_backend.storage.exception;

import org.springframework.http.HttpStatus;
import standnote_backend.exception.ApiException;

public class StorageOperationException extends ApiException {
    public StorageOperationException(String message) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
    }

    public StorageOperationException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
        initCause(cause);
    }
}

