package standnote_backend.email.config;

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
@ConfigurationProperties(prefix = "email")
public class EmailProperties {

    private boolean enabled = true;
    private String provider = "RESEND";
    private String fromAddress = "";
    private String fromName = "StandNote";
    private String replyTo = "";

    private Resend resend = new Resend();
    private Verification verification = new Verification();
    private Delivery delivery = new Delivery();

    @Getter
    @Setter
    public static class Resend {
        private String apiKey = "";
        private String baseUrl = "https://api.resend.com";
        @Min(1)
        private int timeoutSeconds = 30;
    }

    @Getter
    @Setter
    public static class Verification {
        private boolean required = true;
        private String secret = "";
        @Min(6)
        private int otpLength = 6;
        @Min(1)
        private int otpExpirationMinutes = 10;
        @Min(1)
        private int linkExpirationMinutes = 30;
        @Min(1)
        private int maxAttempts = 5;
        @Min(1)
        private int resendCooldownSeconds = 60;
        @Min(1)
        private int maxResendsPerHour = 5;
    }

    @Getter
    @Setter
    public static class Delivery {
        private String payloadEncryptionKey = "";
        @Min(1)
        private int maxAttempts = 5;
        @NotNull
        private Duration retryInitialDelay = Duration.ofSeconds(30);
        @NotNull
        private Duration retryMaxDelay = Duration.ofMinutes(15);
    }
}
