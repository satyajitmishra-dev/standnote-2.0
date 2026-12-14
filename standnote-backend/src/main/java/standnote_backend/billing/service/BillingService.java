package standnote_backend.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.config.RazorpayProperties;
import standnote_backend.billing.dto.BillingPaymentDto;
import standnote_backend.billing.dto.ChangePlanRequestDto;
import standnote_backend.billing.dto.CheckoutRequestDto;
import standnote_backend.billing.dto.CheckoutResponseDto;
import standnote_backend.billing.dto.StorageUsageResponseDto;
import standnote_backend.billing.dto.VerifyPaymentRequestDto;
import standnote_backend.billing.entity.BillingPayment;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.entity.SubscriptionUsage;
import standnote_backend.billing.enums.BillingCycle;
import standnote_backend.billing.enums.PaymentStatus;
import standnote_backend.billing.enums.SubscriptionPlanCode;
import standnote_backend.billing.enums.SubscriptionStatus;
import standnote_backend.billing.provider.RazorpayPaymentProvider;
import standnote_backend.billing.repository.BillingPaymentRepository;
import standnote_backend.billing.repository.SubscriptionRepository;
import standnote_backend.billing.repository.SubscriptionUsageRepository;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.UserRepository;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillingService {

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionUsageRepository usageRepository;
    private final BillingPaymentRepository paymentRepository;
    private final SubscriptionPlanService planService;
    private final SubscriptionService subscriptionService;
    private final RazorpayPaymentProvider razorpayProvider;
    private final RazorpayProperties razorpayProperties;
    private final BillingNotificationService notificationService;

    @Transactional
    public CheckoutResponseDto initiateCheckout(UUID userId, CheckoutRequestDto request) {
        User user = getVerifiedUser(userId);
        if (request.getPlanCode() == SubscriptionPlanCode.SPARK) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FREE_PLAN_NO_CHECKOUT",
                    "Spark is free and does not require payment checkout.");
        }

        SubscriptionPlan plan = planService.getPlan(request.getPlanCode());
        long payablePaise = planService.resolvePayableAmountPaise(plan, request.getBillingCycle());
        long regularPaise = request.getBillingCycle() == BillingCycle.YEARLY
                ? plan.getPriceYearlyPaise()
                : plan.getRegularPriceMonthlyPaise();
        boolean isPromo = request.getPlanCode() == SubscriptionPlanCode.FLOW
                && request.getBillingCycle() == BillingCycle.MONTHLY
                && plan.isOfferEnabled();

        String providerPlanId = razorpayProvider.resolvePlanId(
                request.getPlanCode(), request.getBillingCycle(), plan.isOfferEnabled());

        JsonNode rzpSub = razorpayProvider.createSubscription(
                providerPlanId,
                razorpayProperties.getRazorpay().getSubscriptionTotalCount(),
                Map.of(
                        "user_id", user.getId().toString(),
                        "plan_code", plan.getCode().name(),
                        "billing_cycle", request.getBillingCycle().name()
                )
        );
        String rzpSubId = rzpSub.path("id").asText();
        if (rzpSubId == null || rzpSubId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "Razorpay did not return a subscription identifier.");
        }

        Instant now = Instant.now();
        Instant periodEnd = request.getBillingCycle() == BillingCycle.YEARLY
                ? now.plus(365, ChronoUnit.DAYS)
                : now.plus(30, ChronoUnit.DAYS);

        Subscription pendingSub = Subscription.builder()
                .user(user)
                .planCode(plan.getCode())
                .status(SubscriptionStatus.PENDING_PAYMENT)
                .billingCycle(request.getBillingCycle())
                .agreedAmountPaise(payablePaise)
                .regularAmountPaise(regularPaise)
                .currency(plan.getCurrency())
                .promotional(isPromo)
                .provider("RAZORPAY")
                .providerSubscriptionId(rzpSubId)
                .providerPlanId(providerPlanId)
                .autopayEnabled(false)
                .currentPeriodStart(now)
                .currentPeriodEnd(periodEnd)
                .build();

        pendingSub = subscriptionRepository.save(pendingSub);

        String authSummary = String.format(
                "Authorizes recurring AutoPay of INR %d/%s for %s.",
                payablePaise / 100,
                request.getBillingCycle() == BillingCycle.YEARLY ? "year" : "month",
                plan.getName());

        return CheckoutResponseDto.builder()
                .localSubscriptionId(pendingSub.getId())
                .provider("RAZORPAY")
                .razorpayKeyId(razorpayProperties.getRazorpay().getKeyId())
                .razorpaySubscriptionId(rzpSubId)
                .planCode(plan.getCode().name())
                .planName(plan.getName())
                .billingCycle(request.getBillingCycle().name())
                .amountPaise(payablePaise)
                .regularAmountPaise(regularPaise)
                .currency(plan.getCurrency())
                .promotional(isPromo)
                .offerLabel(isPromo ? plan.getOfferLabel() : null)
                .customerName(user.getFullName())
                .customerEmail(user.getEmail())
                .authorizationSummary(authSummary)
                .build();
    }

    @Transactional
    public StorageUsageResponseDto verifyCheckoutPayment(UUID userId, VerifyPaymentRequestDto request) {
        User user = getVerifiedUser(userId);

        boolean validSig = razorpayProvider.verifyCheckoutSignature(
                request.getRazorpayPaymentId(),
                request.getRazorpaySubscriptionId(),
                request.getRazorpaySignature()
        );
        if (!validSig) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PAYMENT_VERIFICATION_FAILED",
                    "Payment signature verification failed.");
        }

        Subscription targetSub = subscriptionRepository.findByProviderSubscriptionId(request.getRazorpaySubscriptionId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBSCRIPTION_NOT_FOUND",
                        "Subscription checkout record not found."));

        if (!targetSub.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "BILLING_PERMISSION_REQUIRED",
                    "You do not have permission to verify this subscription.");
        }

        // Idempotency: if already active and payment already recorded, return current usage
        if (targetSub.getStatus() == SubscriptionStatus.ACTIVE
                && paymentRepository.findByProviderPaymentId(request.getRazorpayPaymentId()).isPresent()) {
            return subscriptionService.getStorageAndUsageResponse(user);
        }

        JsonNode paymentJson = razorpayProvider.fetchPayment(request.getRazorpayPaymentId());
        String pStatus = paymentJson.path("status").asText("");
        long pAmount = paymentJson.path("amount").asLong(-1L);
        String pCurrency = paymentJson.path("currency").asText("");
        String pMethod = paymentJson.path("method").asText("autopay");
        String invoiceId = paymentJson.path("invoice_id").asText(null);

        if (!"captured".equalsIgnoreCase(pStatus) && !"authorized".equalsIgnoreCase(pStatus)) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "PAYMENT_NOT_CAPTURED",
                    "Payment has not been completed yet (status: " + pStatus + ").");
        }
        if (!targetSub.getCurrency().equalsIgnoreCase(pCurrency) || pAmount < targetSub.getAgreedAmountPaise()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PAYMENT_VERIFICATION_FAILED",
                    "Verified payment amount or currency does not match the billing agreement.");
        }

        activateSubscriptionAndRecordPayment(
                targetSub,
                request.getRazorpayPaymentId(),
                invoiceId,
                pAmount,
                pMethod,
                "captured".equalsIgnoreCase(pStatus) ? PaymentStatus.CAPTURED : PaymentStatus.AUTHORIZED
        );

        return subscriptionService.getStorageAndUsageResponse(user);
    }

    @Transactional
    public void activateSubscriptionAndRecordPayment(
            Subscription targetSub,
            String providerPaymentId,
            String invoiceId,
            long amountPaise,
            String paymentMethod,
            PaymentStatus paymentStatus
    ) {
        User user = targetSub.getUser();

        final Subscription initialSub = targetSub;
        // Supersede any existing active/free subscription safely without duplicate billing
        subscriptionRepository.findCurrentByUserId(user.getId()).ifPresent(existing -> {
            if (!existing.getId().equals(initialSub.getId())) {
                if ("RAZORPAY".equalsIgnoreCase(existing.getProvider())
                        && existing.getProviderSubscriptionId() != null
                        && existing.getStatus() == SubscriptionStatus.ACTIVE) {
                    try {
                        razorpayProvider.cancelSubscription(existing.getProviderSubscriptionId(), false);
                    } catch (Exception ex) {
                        log.warn("Could not cancel superseded Razorpay subscription {}: {}",
                                existing.getProviderSubscriptionId(), ex.getMessage());
                    }
                }
                existing.setStatus(SubscriptionStatus.CANCELLED);
                existing.setAutopayEnabled(false);
                existing.setEndedAt(Instant.now());
                subscriptionRepository.saveAndFlush(existing);
            }
        });

        Instant now = Instant.now();
        Instant periodEnd = targetSub.getBillingCycle() == BillingCycle.YEARLY
                ? now.plus(365, ChronoUnit.DAYS)
                : now.plus(30, ChronoUnit.DAYS);

        targetSub.setStatus(SubscriptionStatus.ACTIVE);
        targetSub.setAutopayEnabled(true);
        targetSub.setCancelAtPeriodEnd(false);
        targetSub.setCurrentPeriodStart(now);
        targetSub.setCurrentPeriodEnd(periodEnd);
        targetSub.setNextBillingAt(periodEnd);
        final Subscription activatedSub = subscriptionRepository.saveAndFlush(targetSub);

        SubscriptionUsage usage = subscriptionService.ensureUsageRecord(user, activatedSub);
        usage.setSubscriptionId(activatedSub.getId());
        usage.setPeriodStart(now);
        usage.setPeriodEnd(periodEnd);
        usage.setUsedTranscriptionSeconds(0L);
        usage.setReservedTranscriptionSeconds(0L);
        usage.setMeetingsProcessedCount(0);
        usageRepository.save(usage);

        BillingPayment payment = paymentRepository.findByProviderPaymentId(providerPaymentId)
                .orElseGet(() -> BillingPayment.builder()
                        .user(user)
                        .subscriptionId(activatedSub.getId())
                        .planCode(activatedSub.getPlanCode())
                        .billingCycle(activatedSub.getBillingCycle())
                        .amountPaise(amountPaise)
                        .currency(activatedSub.getCurrency())
                        .status(paymentStatus)
                        .provider("RAZORPAY")
                        .providerPaymentId(providerPaymentId)
                        .providerSubscriptionId(activatedSub.getProviderSubscriptionId())
                        .providerInvoiceId(invoiceId)
                        .paymentMethod(paymentMethod)
                        .paidAt(now)
                        .build());
        payment = paymentRepository.save(payment);

        SubscriptionPlan plan = planService.getPlan(activatedSub.getPlanCode());
        notificationService.notifySubscriptionActivated(
                user, activatedSub.getId(), plan.getName(), amountPaise, periodEnd);
        notificationService.notifyPaymentSuccess(
                user, payment.getId(), plan.getName(), amountPaise, providerPaymentId, periodEnd);
    }

    @Transactional
    public Object changePlan(UUID userId, ChangePlanRequestDto request) {
        if (request.getTargetPlanCode() == SubscriptionPlanCode.SPARK) {
            return cancelAutoPay(userId);
        }
        CheckoutRequestDto checkout = new CheckoutRequestDto();
        checkout.setPlanCode(request.getTargetPlanCode());
        checkout.setBillingCycle(request.getBillingCycle());
        return initiateCheckout(userId, checkout);
    }

    @Transactional
    public StorageUsageResponseDto cancelAutoPay(UUID userId) {
        User user = getVerifiedUser(userId);
        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(user);
        if (sub.getPlanCode() == SubscriptionPlanCode.SPARK || sub.getStatus() == SubscriptionStatus.FREE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_ACTIVE_PAID_SUBSCRIPTION",
                    "You are currently on the free Spark plan.");
        }
        if (sub.getStatus() == SubscriptionStatus.CANCEL_AT_PERIOD_END) {
            return subscriptionService.getStorageAndUsageResponse(user);
        }

        if ("RAZORPAY".equalsIgnoreCase(sub.getProvider()) && sub.getProviderSubscriptionId() != null) {
            razorpayProvider.cancelSubscription(sub.getProviderSubscriptionId(), true);
        }

        sub.setStatus(SubscriptionStatus.CANCEL_AT_PERIOD_END);
        sub.setCancelAtPeriodEnd(true);
        sub.setAutopayEnabled(false);
        sub.setCancelledAt(Instant.now());
        subscriptionRepository.save(sub);

        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());
        notificationService.notifySubscriptionCancelled(user, sub.getId(), plan.getName(), sub.getCurrentPeriodEnd());
        return subscriptionService.getStorageAndUsageResponse(user);
    }

    @Transactional(readOnly = true)
    public Page<BillingPaymentDto> getPaymentHistory(UUID userId, Pageable pageable) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(BillingPaymentDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public BillingPaymentDto getPaymentStatus(UUID userId, UUID paymentId) {
        BillingPayment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment record not found"));
        if (!payment.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "BILLING_PERMISSION_REQUIRED",
                    "Access denied for payment record.");
        }
        return BillingPaymentDto.fromEntity(payment);
    }

    private User getVerifiedUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (!user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before managing billing.");
        }
        return user;
    }
}
