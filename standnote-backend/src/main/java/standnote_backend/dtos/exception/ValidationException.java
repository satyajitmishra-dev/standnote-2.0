package standnote_backend.dtos.exception;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

@Getter
@Setter
public class ValidationException extends ExceptionResponse {

    public ValidationException() {
        super();
        setSuccess(false);
        setStatus(400);
        setErrorCode("VALIDATION_FAILED");
        setMessage("Please correct the highlighted fields.");
        setFieldErrors(Collections.emptyMap());
    }

    public ValidationException(LocalDateTime timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors) {
        super(false, status, "VALIDATION_FAILED", message, fieldErrors != null ? fieldErrors : Collections.emptyMap(), timestamp, error, path);
    }
}
