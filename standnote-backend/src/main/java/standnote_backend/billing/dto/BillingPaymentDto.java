package standnote_backend.billing.dto;

import lombok.Builder;
import lombok.Getter;
import standnote_backend.billing.entity.BillingPayment;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class BillingPaymentDto {

    private UUID id;
    private UUID subscriptionId;
    private String planCode;
    private String billingCycle;
    private long amountPaise;
    private String currency;
    private String status;
    private String provider;
    private String providerPaymentId;
    private String providerInvoiceId;
    private String paymentMethod;
    private String failureReason;
    private Instant paidAt;
    private Instant createdAt;

    public static BillingPaymentDto fromEntity(BillingPayment p) {
        return BillingPaymentDto.builder()
                .id(p.getId())
                .subscriptionId(p.getSubscriptionId())
                .planCode(p.getPlanCode().name())
                .billingCycle(p.getBillingCycle().name())
                .amountPaise(p.getAmountPaise())
                .currency(p.getCurrency())
                .status(p.getStatus().name())
                .provider(p.getProvider())
                .providerPaymentId(p.getProviderPaymentId())
                .providerInvoiceId(p.getProviderInvoiceId())
                .paymentMethod(p.getPaymentMethod())
                .failureReason(p.getFailureReason())
                .paidAt(p.getPaidAt())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
