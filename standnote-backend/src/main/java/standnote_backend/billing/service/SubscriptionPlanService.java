package standnote_backend.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.config.SubscriptionProperties;
import standnote_backend.billing.dto.SubscriptionPlanDto;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.enums.BillingCycle;
import standnote_backend.billing.enums.SubscriptionPlanCode;
import standnote_backend.billing.repository.SubscriptionPlanRepository;
import standnote_backend.exception.ApiException;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionPlanService {

    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionProperties properties;

    /**
     * Synchronizes centralized application.properties plan settings into subscription_plans
     * so configuration changes take effect without modifying applied Flyway migrations.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void syncPlanCatalogOnStartup() {
        syncPlan(SubscriptionPlanCode.SPARK, "Spark",
                "Free forever for individual builders and solo researchers.",
                0L, properties.getSpark().getPriceMonthlyPaise(), 0L,
                false, null, null,
                properties.getSpark().getMaxUploadBytes(),
                properties.getSpark().getStorageLimitBytes(),
                properties.getSpark().getMonthlyTranscriptionMinutes(),
                properties.getSpark().getMonthlyMeetingLimit(),
                properties.getSpark().getMaxMeetingDurationMinutes(),
                properties.getSpark().getMaxWorkspaces(),
                properties.getSpark().getMaxMembers(),
                properties.getSpark().getRetentionDays(),
                false, false, false);

        long flowMonthly = properties.getFlow().isOfferEnabled()
                ? properties.getFlow().getOfferPriceMonthlyPaise()
                : properties.getFlow().getRegularPriceMonthlyPaise();

        syncPlan(SubscriptionPlanCode.FLOW, "Flow",
                "Special Launch Offer for growing product and engineering teams.",
                properties.getFlow().getRegularPriceMonthlyPaise(),
                flowMonthly,
                properties.getFlow().getPriceYearlyPaise(),
                properties.getFlow().isOfferEnabled(),
                properties.getFlow().isOfferEnabled() ? properties.getFlow().getOfferLabel() : null,
                properties.getFlow().isOfferEnabled() ? properties.getFlow().getOfferExpiresAt() : null,
                properties.getFlow().getMaxUploadBytes(),
                properties.getFlow().getStorageLimitBytes(),
                properties.getFlow().getMonthlyTranscriptionMinutes(),
                properties.getFlow().getMonthlyMeetingLimit(),
                properties.getFlow().getMaxMeetingDurationMinutes(),
                properties.getFlow().getMaxWorkspaces(),
                properties.getFlow().getMaxMembers(),
                properties.getFlow().getRetentionDays(),
                true, false, true);

        syncPlan(SubscriptionPlanCode.SUMMIT, "Summit",
                "High-capacity AI intelligence and priority processing at scale.",
                properties.getSummit().getPriceMonthlyPaise(),
                properties.getSummit().getPriceMonthlyPaise(),
                properties.getSummit().getPriceYearlyPaise(),
                false, null, null,
                properties.getSummit().getMaxUploadBytes(),
                properties.getSummit().getStorageLimitBytes(),
                properties.getSummit().getMonthlyTranscriptionMinutes(),
                properties.getSummit().getMonthlyMeetingLimit(),
                properties.getSummit().getMaxMeetingDurationMinutes(),
                properties.getSummit().getMaxWorkspaces(),
                properties.getSummit().getMaxMembers(),
                properties.getSummit().getRetentionDays(),
                true, true, true);

        log.info("Synchronized subscription_plans catalog (flowOfferEnabled={}, flowMonthlyPaise={})",
                properties.getFlow().isOfferEnabled(), flowMonthly);
    }

    private void syncPlan(
            SubscriptionPlanCode code,
            String name,
            String tagline,
            long regularMonthlyPaise,
            long monthlyPaise,
            long yearlyPaise,
            boolean offerEnabled,
            String offerLabel,
            java.time.Instant offerExpiresAt,
            long maxUploadBytes,
            long storageLimitBytes,
            int monthlyTranscriptionMinutes,
            int monthlyMeetingLimit,
            int maxMeetingDurationMinutes,
            int maxWorkspaces,
            int maxMembers,
            int retentionDays,
            boolean autopaySupported,
            boolean priorityProcessing,
            boolean advancedAnalytics
    ) {
        SubscriptionPlan plan = planRepository.findById(code).orElseGet(() ->
                SubscriptionPlan.builder().code(code).active(true).build());
        plan.setName(name);
        plan.setTagline(tagline);
        plan.setCurrency(properties.getCurrency());
        plan.setRegularPriceMonthlyPaise(regularMonthlyPaise);
        plan.setPriceMonthlyPaise(monthlyPaise);
        plan.setPriceYearlyPaise(yearlyPaise);
        plan.setOfferEnabled(offerEnabled);
        plan.setOfferLabel(offerLabel);
        plan.setOfferExpiresAt(offerExpiresAt);
        plan.setMaxUploadBytes(maxUploadBytes);
        plan.setStorageLimitBytes(storageLimitBytes);
        plan.setMonthlyTranscriptionMinutes(monthlyTranscriptionMinutes);
        plan.setMonthlyMeetingLimit(monthlyMeetingLimit);
        plan.setMaxMeetingDurationMinutes(maxMeetingDurationMinutes);
        plan.setMaxWorkspaces(maxWorkspaces);
        plan.setMaxMembers(maxMembers);
        plan.setRetentionDays(retentionDays);
        plan.setAutopaySupported(autopaySupported);
        plan.setPriorityProcessing(priorityProcessing);
        plan.setAdvancedAnalytics(advancedAnalytics);
        plan.setActive(true);
        planRepository.save(plan);
    }

    @Transactional(readOnly = true)
    public List<SubscriptionPlanDto> getPublicPlans() {
        return planRepository.findByActiveTrueOrderByPriceMonthlyPaiseAsc().stream()
                .map(plan -> SubscriptionPlanDto.fromEntity(plan, isAnnualPurchaseVisible(plan)))
                .toList();
    }

    @Transactional(readOnly = true)
    public SubscriptionPlan getPlan(SubscriptionPlanCode code) {
        return planRepository.findById(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subscription plan not found: " + code));
    }

    public boolean isAnnualPurchaseVisible(SubscriptionPlan plan) {
        if (plan.getCode() == SubscriptionPlanCode.FLOW && plan.isOfferEnabled()
                && plan.getPriceMonthlyPaise() * 12L < plan.getPriceYearlyPaise()) {
            // Hide Flow annual ₹4,990 while ₹49/month promotional offer makes annual commercially unsuitable
            return false;
        }
        return plan.getPriceYearlyPaise() > 0;
    }

    public long resolvePayableAmountPaise(SubscriptionPlan plan, BillingCycle cycle) {
        if (cycle == BillingCycle.YEARLY) {
            if (!isAnnualPurchaseVisible(plan)) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Annual billing is not available for Flow while the ₹49/month launch offer is active.");
            }
            return plan.getPriceYearlyPaise();
        }
        return plan.getPriceMonthlyPaise();
    }
}
