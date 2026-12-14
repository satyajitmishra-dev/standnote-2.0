package standnote_backend.dtos.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExceptionResponse {

    @Builder.Default
    private boolean success = false;

    private int status;

    private String errorCode;

    private String message;

    @Builder.Default
    private Map<String, String> fieldErrors = Collections.emptyMap();

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;

    private String error;

    private String path;

    public ExceptionResponse(LocalDateTime timestamp, int status, String error, String message, String path) {
        this.success = false;
        this.status = status;
        this.errorCode = "HTTP_" + status;
        this.message = message;
        this.fieldErrors = Collections.emptyMap();
        this.timestamp = timestamp;
        this.error = error;
        this.path = path;
    }
}
