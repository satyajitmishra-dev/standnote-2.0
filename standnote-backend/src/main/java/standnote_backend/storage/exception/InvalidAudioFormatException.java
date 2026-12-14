package standnote_backend.storage.exception;

import org.springframework.http.HttpStatus;
import standnote_backend.exception.ApiException;

public class InvalidAudioFormatException extends ApiException {
    public InvalidAudioFormatException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}

