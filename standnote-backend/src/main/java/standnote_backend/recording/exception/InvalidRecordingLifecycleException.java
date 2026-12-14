package standnote_backend.recording.exception;

import org.springframework.http.HttpStatus;
import standnote_backend.exception.ApiException;

public class InvalidRecordingLifecycleException extends ApiException {
    public InvalidRecordingLifecycleException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}

