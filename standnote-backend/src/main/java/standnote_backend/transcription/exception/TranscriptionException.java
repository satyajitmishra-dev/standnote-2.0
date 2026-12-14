package standnote_backend.transcription.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import standnote_backend.exception.ApiException;

@Getter
public class TranscriptionException extends ApiException {

    private final String errorCode;

    public TranscriptionException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
        this.errorCode = "TRANSCRIPTION_ERROR";
    }

    public TranscriptionException(String errorCode, String message) {
        super(HttpStatus.BAD_REQUEST, message);
        this.errorCode = errorCode;
    }

    public TranscriptionException(HttpStatus status, String errorCode, String message) {
        super(status, message);
        this.errorCode = errorCode;
    }

    public TranscriptionException(HttpStatus status, String message) {
        super(status, message);
        this.errorCode = "TRANSCRIPTION_ERROR";
    }

    public TranscriptionException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
        this.errorCode = "INTERNAL_TRANSCRIPTION_ERROR";
        initCause(cause);
    }

    public TranscriptionException(HttpStatus status, String errorCode, String message, Throwable cause) {
        super(status, message);
        this.errorCode = errorCode;
        initCause(cause);
    }

    public TranscriptionException(String errorCode, String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
        this.errorCode = errorCode;
        initCause(cause);
    }
}
