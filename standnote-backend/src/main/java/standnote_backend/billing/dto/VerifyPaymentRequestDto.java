package standnote_backend.billing.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerifyPaymentRequestDto {

    @NotBlank(message = "Razorpay payment ID is required")
    private String razorpayPaymentId;

    @NotBlank(message = "Razorpay subscription ID is required")
    private String razorpaySubscriptionId;

    @NotBlank(message = "Razorpay signature is required")
    private String razorpaySignature;
}
