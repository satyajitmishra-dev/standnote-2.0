package standnote_backend.billing.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

@Getter
public class QuotaExceededException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final Map<String, Object> details;
    private final boolean upgradeAvailable;
    private final String recommendedPlan;
    private final String actionUrl;

    public QuotaExceededException(
            HttpStatus status,
            String errorCode,
            String message,
            Map<String, Object> details,
            boolean upgradeAvailable,
            String recommendedPlan,
            String actionUrl
    ) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
        this.details = details;
        this.upgradeAvailable = upgradeAvailable;
        this.recommendedPlan = recommendedPlan;
        this.actionUrl = actionUrl;
    }
}
