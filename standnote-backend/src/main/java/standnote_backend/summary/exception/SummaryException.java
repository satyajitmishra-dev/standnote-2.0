package standnote_backend.summary.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import standnote_backend.exception.ApiException;

@Getter
public class SummaryException extends ApiException {

    private final String errorCode;

    public SummaryException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
        this.errorCode = "SUMMARY_ERROR";
    }

    public SummaryException(String errorCode, String message) {
        super(HttpStatus.BAD_REQUEST, message);
        this.errorCode = errorCode;
    }

    public SummaryException(HttpStatus status, String errorCode, String message) {
        super(status, message);
        this.errorCode = errorCode;
    }

    public SummaryException(HttpStatus status, String message) {
        super(status, message);
        this.errorCode = "SUMMARY_ERROR";
    }

    public SummaryException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
        this.errorCode = "INTERNAL_SUMMARY_ERROR";
        initCause(cause);
    }

    public SummaryException(String errorCode, String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
        this.errorCode = errorCode;
        initCause(cause);
    }

    public SummaryException(HttpStatus status, String errorCode, String message, Throwable cause) {
        super(status, message);
        this.errorCode = errorCode;
        initCause(cause);
    }
}
