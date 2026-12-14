package standnote_backend.billing.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class CheckoutResponseDto {
    private UUID localSubscriptionId;
    private String provider;
    private String razorpayKeyId;
    private String razorpaySubscriptionId;
    private String planCode;
    private String planName;
    private String billingCycle;
    private long amountPaise;
    private long regularAmountPaise;
    private String currency;
    private boolean promotional;
    private String offerLabel;
    private String customerName;
    private String customerEmail;
    private String authorizationSummary;
}
