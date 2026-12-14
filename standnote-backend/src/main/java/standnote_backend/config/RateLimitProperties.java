package standnote_backend.config;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;

    private boolean trustForwardedHeaders = false;

    @Min(1)
    private int authRequestsPerMinute = 20;

    @Min(1)
    private int aiAndUploadRequestsPerMinute = 30;

    @Min(1)
    private int orgCreateRequestsPerMinute = 10;
}
