package standnote_backend.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.entity.BillingPayment;
import standnote_backend.billing.entity.BillingWebhookEvent;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.entity.SubscriptionUsage;
import standnote_backend.billing.enums.BillingCycle;
import standnote_backend.billing.enums.PaymentStatus;
import standnote_backend.billing.enums.SubscriptionStatus;
import standnote_backend.billing.provider.RazorpayPaymentProvider;
import standnote_backend.billing.repository.BillingPaymentRepository;
import standnote_backend.billing.repository.BillingWebhookEventRepository;
import standnote_backend.billing.repository.SubscriptionRepository;
import standnote_backend.billing.repository.SubscriptionUsageRepository;
import standnote_backend.exception.ApiException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RazorpayWebhookService {

    private final RazorpayPaymentProvider razorpayProvider;
    private final BillingWebhookEventRepository webhookRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionUsageRepository usageRepository;
    private final BillingPaymentRepository paymentRepository;
    private final BillingService billingService;
    private final SubscriptionService subscriptionService;
    private final SubscriptionPlanService planService;
    private final BillingNotificationService notificationService;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Transactional
    public void processWebhook(String rawPayload, String signature, String headerEventId) {
        if (!razorpayProvider.verifyWebhookSignature(rawPayload, signature)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "WEBHOOK_SIGNATURE_INVALID",
                    "Invalid Razorpay webhook signature");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawPayload);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD",
                    "Malformed Razorpay webhook JSON");
        }

        String eventType = root.path("event").asText("unknown");
        String eventId = (headerEventId != null && !headerEventId.isBlank())
                ? headerEventId.trim()
                : eventType + "_" + root.path("created_at").asText("0") + "_" +
                  root.path("payload").path("payment").path("entity").path("id").asText("") + "_" +
                  root.path("payload").path("subscription").path("entity").path("id").asText("");

        if (webhookRepository.findByEventId(eventId).isPresent()) {
            log.info("Ignoring duplicate Razorpay webhook eventId={}", eventId);
            return;
        }

        BillingWebhookEvent record = BillingWebhookEvent.builder()
                .provider("RAZORPAY")
                .eventId(eventId)
                .eventType(eventType)
                .signatureVerified(true)
                .payloadJson(rawPayload)
                .processingStatus("RECEIVED")
                .build();
        try {
            record = webhookRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            return;
        }

        try {
            handleEvent(eventType, root.path("payload"));
            record.setProcessingStatus("PROCESSED");
            record.setProcessedAt(Instant.now());
            webhookRepository.save(record);
        } catch (Exception ex) {
            log.error("Failed processing Razorpay webhook eventId={}, type={}: {}",
                    eventId, eventType, ex.getMessage());
            record.setProcessingStatus("FAILED");
            record.setErrorMessage(ex.getMessage() != null && ex.getMessage().length() > 450
                    ? ex.getMessage().substring(0, 450)
                    : ex.getMessage());
            webhookRepository.save(record);
            throw ex;
        }
    }

    private void handleEvent(String eventType, JsonNode payload) {
        JsonNode subEntity = payload.path("subscription").path("entity");
        JsonNode payEntity = payload.path("payment").path("entity");

        String rzpSubId = subEntity.path("id").asText(null);
        if (rzpSubId == null || rzpSubId.isBlank()) {
            rzpSubId = payEntity.path("subscription_id").asText(null);
        }
        if (rzpSubId == null || rzpSubId.isBlank()) {
            return;
        }

        Subscription localSub = subscriptionRepository.findByProviderSubscriptionId(rzpSubId).orElse(null);
        if (localSub == null) {
            log.warn("No local subscription matched Razorpay subscriptionId={}", rzpSubId);
            return;
        }

        switch (eventType) {
            case "subscription.authenticated" -> {
                if (localSub.getStatus() == SubscriptionStatus.PENDING_PAYMENT) {
                    localSub.setStatus(SubscriptionStatus.PENDING_AUTHORIZATION);
                    subscriptionRepository.save(localSub);
                }
            }
            case "subscription.activated", "subscription.charged" -> {
                String paymentId = payEntity.path("id").asText(null);
                long amount = payEntity.path("amount").asLong(localSub.getAgreedAmountPaise());
                String method = payEntity.path("method").asText("autopay");
                String invoiceId = payEntity.path("invoice_id").asText(null);

                if (paymentId != null && !paymentId.isBlank()) {
                    if (localSub.getStatus() == SubscriptionStatus.ACTIVE) {
                        // Renewal charge on existing active subscription
                        if (paymentRepository.findByProviderPaymentId(paymentId).isEmpty()) {
                            handleRenewalCharge(localSub, paymentId, invoiceId, amount, method);
                        }
                    } else {
                        billingService.activateSubscriptionAndRecordPayment(
                                localSub, paymentId, invoiceId, amount, method, PaymentStatus.CAPTURED);
                    }
                }
            }
            case "subscription.pending", "subscription.halted", "payment.failed" -> {
                localSub.setStatus(SubscriptionStatus.PAST_DUE);
                subscriptionRepository.save(localSub);

                String paymentId = payEntity.path("id").asText(null);
                String reason = payEntity.path("error_description").asText("Recurring payment failed");
                if (paymentId != null && !paymentId.isBlank()
                        && paymentRepository.findByProviderPaymentId(paymentId).isEmpty()) {
                    paymentRepository.save(BillingPayment.builder()
                            .user(localSub.getUser())
                            .subscriptionId(localSub.getId())
                            .planCode(localSub.getPlanCode())
                            .billingCycle(localSub.getBillingCycle())
                            .amountPaise(localSub.getAgreedAmountPaise())
                            .currency(localSub.getCurrency())
                            .status(PaymentStatus.FAILED)
                            .provider("RAZORPAY")
                            .providerPaymentId(paymentId)
                            .providerSubscriptionId(rzpSubId)
                            .failureReason(reason)
                            .build());
                }
                SubscriptionPlan plan = planService.getPlan(localSub.getPlanCode());
                notificationService.notifyPaymentFailed(
                        localSub.getUser(), UUID.randomUUID(), plan.getName(), reason);
            }
            case "subscription.cancelled", "subscription.completed" -> {
                localSub.setAutopayEnabled(false);
                if (localSub.getCurrentPeriodEnd().isAfter(Instant.now())) {
                    localSub.setStatus(SubscriptionStatus.CANCEL_AT_PERIOD_END);
                    localSub.setCancelAtPeriodEnd(true);
                } else {
                    localSub.setStatus(SubscriptionStatus.CANCELLED);
                    localSub.setEndedAt(Instant.now());
                }
                localSub.setCancelledAt(Instant.now());
                subscriptionRepository.save(localSub);

                SubscriptionPlan plan = planService.getPlan(localSub.getPlanCode());
                notificationService.notifySubscriptionCancelled(
                        localSub.getUser(), localSub.getId(), plan.getName(), localSub.getCurrentPeriodEnd());
            }
            default -> log.debug("Unhandled Razorpay event type={}", eventType);
        }
    }

    private void handleRenewalCharge(
            Subscription sub,
            String paymentId,
            String invoiceId,
            long amount,
            String method
    ) {
        Instant now = Instant.now();
        Instant nextEnd = sub.getBillingCycle() == BillingCycle.YEARLY
                ? now.plus(365, ChronoUnit.DAYS)
                : now.plus(30, ChronoUnit.DAYS);

        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setAutopayEnabled(true);
        sub.setCurrentPeriodStart(now);
        sub.setCurrentPeriodEnd(nextEnd);
        sub.setNextBillingAt(nextEnd);
        subscriptionRepository.save(sub);

        SubscriptionUsage usage = subscriptionService.ensureUsageRecord(sub.getUser(), sub);
        usage.setPeriodStart(now);
        usage.setPeriodEnd(nextEnd);
        usage.setUsedTranscriptionSeconds(0L);
        usage.setReservedTranscriptionSeconds(0L);
        usage.setMeetingsProcessedCount(0);
        usageRepository.save(usage);

        BillingPayment payment = paymentRepository.save(BillingPayment.builder()
                .user(sub.getUser())
                .subscriptionId(sub.getId())
                .planCode(sub.getPlanCode())
                .billingCycle(sub.getBillingCycle())
                .amountPaise(amount)
                .currency(sub.getCurrency())
                .status(PaymentStatus.CAPTURED)
                .provider("RAZORPAY")
                .providerPaymentId(paymentId)
                .providerSubscriptionId(sub.getProviderSubscriptionId())
                .providerInvoiceId(invoiceId)
                .paymentMethod(method)
                .paidAt(now)
                .build());

        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        notificationService.notifyPaymentSuccess(
                sub.getUser(), payment.getId(), plan.getName(), amount, paymentId, nextEnd);
    }
}
