package standnote_backend.actionitem.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import standnote_backend.exception.ApiException;

@Getter
public class ActionItemException extends ApiException {

    private final String errorCode;

    public ActionItemException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
        this.errorCode = "ACTION_ITEM_ERROR";
    }

    public ActionItemException(String errorCode, String message) {
        super(HttpStatus.BAD_REQUEST, message);
        this.errorCode = errorCode;
    }

    public ActionItemException(HttpStatus status, String errorCode, String message) {
        super(status, message);
        this.errorCode = errorCode;
    }

    public ActionItemException(HttpStatus status, String message) {
        super(status, message);
        this.errorCode = "ACTION_ITEM_ERROR";
    }

    public ActionItemException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
        this.errorCode = "INTERNAL_ACTION_ITEM_ERROR";
        initCause(cause);
    }

    public ActionItemException(HttpStatus status, String errorCode, String message, Throwable cause) {
        super(status, message);
        this.errorCode = errorCode;
        initCause(cause);
    }
}

