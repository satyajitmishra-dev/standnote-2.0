package standnote_backend.billing.dto;

import lombok.Builder;
import lombok.Getter;
import standnote_backend.billing.entity.SubscriptionPlan;

import java.time.Instant;

@Getter
@Builder
public class SubscriptionPlanDto {

    private String code;
    private String name;
    private String tagline;
    private String currency;
    private long regularPriceMonthlyPaise;
    private long priceMonthlyPaise;
    private long priceYearlyPaise;
    private boolean annualPurchaseVisible;
    private boolean offerEnabled;
    private String offerLabel;
    private Instant offerExpiresAt;
    private int discountPercentage;
    private long maxUploadBytes;
    private long storageLimitBytes;
    private int monthlyTranscriptionMinutes;
    private int monthlyMeetingLimit;
    private int maxMeetingDurationMinutes;
    private int maxWorkspaces;
    private int maxMembers;
    private int retentionDays;
    private boolean autopaySupported;
    private boolean priorityProcessing;
    private boolean advancedAnalytics;

    public static SubscriptionPlanDto fromEntity(SubscriptionPlan plan, boolean annualVisible) {
        int discountPct = 0;
        if (plan.isOfferEnabled() && plan.getRegularPriceMonthlyPaise() > 0
                && plan.getPriceMonthlyPaise() < plan.getRegularPriceMonthlyPaise()) {
            discountPct = (int) Math.round(
                    (1.0 - ((double) plan.getPriceMonthlyPaise() / plan.getRegularPriceMonthlyPaise())) * 100.0
            );
        }

        return SubscriptionPlanDto.builder()
                .code(plan.getCode().name())
                .name(plan.getName())
                .tagline(plan.getTagline())
                .currency(plan.getCurrency())
                .regularPriceMonthlyPaise(plan.getRegularPriceMonthlyPaise())
                .priceMonthlyPaise(plan.getPriceMonthlyPaise())
                .priceYearlyPaise(plan.getPriceYearlyPaise())
                .annualPurchaseVisible(annualVisible)
                .offerEnabled(plan.isOfferEnabled())
                .offerLabel(plan.getOfferLabel())
                .offerExpiresAt(plan.getOfferExpiresAt())
                .discountPercentage(discountPct)
                .maxUploadBytes(plan.getMaxUploadBytes())
                .storageLimitBytes(plan.getStorageLimitBytes())
                .monthlyTranscriptionMinutes(plan.getMonthlyTranscriptionMinutes())
                .monthlyMeetingLimit(plan.getMonthlyMeetingLimit())
                .maxMeetingDurationMinutes(plan.getMaxMeetingDurationMinutes())
                .maxWorkspaces(plan.getMaxWorkspaces())
                .maxMembers(plan.getMaxMembers())
                .retentionDays(plan.getRetentionDays())
                .autopaySupported(plan.isAutopaySupported())
                .priorityProcessing(plan.isPriorityProcessing())
                .advancedAnalytics(plan.isAdvancedAnalytics())
                .build();
    }
}
