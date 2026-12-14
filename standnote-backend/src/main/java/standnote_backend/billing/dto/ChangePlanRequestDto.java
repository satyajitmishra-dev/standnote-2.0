package standnote_backend.billing.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import standnote_backend.billing.enums.BillingCycle;
import standnote_backend.billing.enums.SubscriptionPlanCode;

@Getter
@Setter
public class ChangePlanRequestDto {
    @NotNull(message = "Target plan code is required")
    private SubscriptionPlanCode targetPlanCode;

    private BillingCycle billingCycle = BillingCycle.MONTHLY;
}
