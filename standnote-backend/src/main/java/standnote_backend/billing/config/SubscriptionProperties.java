package standnote_backend.billing.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "subscription")
public class SubscriptionProperties {

    private String currency = "INR";
    private Spark spark = new Spark();
    private Flow flow = new Flow();
    private Summit summit = new Summit();

    @Getter
    @Setter
    public static class Spark {
        private long priceMonthlyPaise = 0L;
        private long maxUploadBytes = 100_000_000L;
        private long storageLimitBytes = 1_000_000_000L;
        private int monthlyTranscriptionMinutes = 60;
        private int monthlyMeetingLimit = 10;
        private int maxMeetingDurationMinutes = 60;
        private int maxWorkspaces = 1;
        private int maxMembers = 3;
        private int retentionDays = 7;
    }

    @Getter
    @Setter
    public static class Flow {
        private long regularPriceMonthlyPaise = 49900L;
        private long offerPriceMonthlyPaise = 4900L;
        private boolean offerEnabled = true;
        private String offerLabel = "90% OFF Launch Offer";
        private Instant offerExpiresAt;
        private long priceYearlyPaise = 499000L;
        private long maxUploadBytes = 599_000_000L;
        private long storageLimitBytes = 15_000_000_000L;
        private int monthlyTranscriptionMinutes = 300;
        private int monthlyMeetingLimit = 50;
        private int maxMeetingDurationMinutes = 180;
        private int maxWorkspaces = 3;
        private int maxMembers = 10;
        private int retentionDays = 90;
    }

    @Getter
    @Setter
    public static class Summit {
        private long priceMonthlyPaise = 149900L;
        private long priceYearlyPaise = 1499000L;
        private long maxUploadBytes = 5_000_000_000L;
        private long storageLimitBytes = 100_000_000_000L;
        private int monthlyTranscriptionMinutes = 1200;
        private int monthlyMeetingLimit = 150;
        private int maxMeetingDurationMinutes = 480;
        private int maxWorkspaces = 10;
        private int maxMembers = 50;
        private int retentionDays = 365;
    }
}
