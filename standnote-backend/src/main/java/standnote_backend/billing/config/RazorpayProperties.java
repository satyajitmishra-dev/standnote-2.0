package standnote_backend.billing.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "payment")
public class RazorpayProperties {

    private boolean enabled = false;
    private String provider = "RAZORPAY";
    private Razorpay razorpay = new Razorpay();

    @Getter
    @Setter
    public static class Razorpay {
        private String keyId = "";
        private String keySecret = "";
        private String webhookSecret = "";
        private String baseUrl = "https://api.razorpay.com/v1";
        private String flowOfferMonthlyPlanId = "";
        private String flowMonthlyPlanId = "";
        private String flowYearlyPlanId = "";
        private String summitMonthlyPlanId = "";
        private String summitYearlyPlanId = "";
        private int subscriptionTotalCount = 120;
    }
}
