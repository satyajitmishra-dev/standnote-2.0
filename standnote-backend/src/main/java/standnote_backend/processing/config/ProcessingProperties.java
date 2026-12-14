package standnote_backend.processing.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "processing")
public class ProcessingProperties {

    private boolean enabled = true;

    @NotNull
    private Duration pollInterval = Duration.ofSeconds(5);

    @Min(1)
    private int workerConcurrency = 2;

    @Min(1)
    private int jobMaxAttempts = 5;

    @NotNull
    private Duration leaseDuration = Duration.ofMinutes(5);

    @NotNull
    private Duration retryInitialDelay = Duration.ofSeconds(30);

    @NotNull
    private Duration retryMaxDelay = Duration.ofMinutes(15);
}
