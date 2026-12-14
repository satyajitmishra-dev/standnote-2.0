package standnote_backend.meeting.exception;

import org.springframework.http.HttpStatus;
import standnote_backend.exception.ApiException;

public class InvalidMeetingLifecycleException extends ApiException {
    public InvalidMeetingLifecycleException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}

