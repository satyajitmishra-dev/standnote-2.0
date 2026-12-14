package standnote_backend.billing.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import standnote_backend.billing.enums.BillingCycle;
import standnote_backend.billing.enums.SubscriptionPlanCode;

@Getter
@Setter
public class CheckoutRequestDto {

    @NotNull(message = "Plan code is required")
    private SubscriptionPlanCode planCode;

    @NotNull(message = "Billing cycle is required")
    private BillingCycle billingCycle = BillingCycle.MONTHLY;
}
