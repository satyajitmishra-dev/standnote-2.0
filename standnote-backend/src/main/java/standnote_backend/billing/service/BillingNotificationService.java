package standnote_backend.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import standnote_backend.email.enums.EmailType;
import standnote_backend.email.service.EmailOutboxService;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.user.User;
import standnote_backend.notification.enums.NotificationType;
import standnote_backend.notification.service.NotificationService;
import standnote_backend.repository.OrganizationMemberRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillingNotificationService {

    private final NotificationService notificationService;
    private final EmailOutboxService emailOutboxService;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public void notifySubscriptionActivated(
            User user,
            UUID subscriptionId,
            String planName,
            long amountPaise,
            Instant nextBillingAt
    ) {
        String amountStr = formatInr(amountPaise);
        String msg = String.format("Your %s subscription (%s) is now active.", planName, amountStr);
        String dedup = "sub_act_" + subscriptionId;

        createUserNotification(user, NotificationType.SUBSCRIPTION_ACTIVATED,
                planName + " Plan Activated", msg, dedup);
        enqueueBillingEmail(user, EmailType.BILLING_SUBSCRIPTION_ACTIVATED, subscriptionId,
                "Subscription Activated: " + planName,
                msg + (nextBillingAt != null ? " Next renewal: " + nextBillingAt : ""),
                "email_sub_act_" + subscriptionId);
    }

    public void notifyPaymentSuccess(
            User user,
            UUID paymentId,
            String planName,
            long amountPaise,
            String paymentReference,
            Instant nextBillingAt
    ) {
        String amountStr = formatInr(amountPaise);
        String msg = String.format("Payment of %s for %s succeeded (Ref: %s).",
                amountStr, planName, paymentReference != null ? paymentReference : "Razorpay");
        createUserNotification(user, NotificationType.PAYMENT_SUCCEEDED,
                "Payment Successful", msg, "pay_ok_" + paymentId);
        enqueueBillingEmail(user, EmailType.BILLING_PAYMENT_SUCCESS, paymentId,
                "StandNote Payment Receipt — " + amountStr,
                msg + (nextBillingAt != null ? " Next billing date: " + nextBillingAt : ""),
                "email_pay_ok_" + paymentId);
    }

    public void notifyPaymentFailed(
            User user,
            UUID resourceId,
            String planName,
            String reason
    ) {
        String msg = String.format(
                "We couldn't renew your %s subscription. Please update your payment method to continue using your paid features.",
                planName);
        String dedup = "pay_fail_" + resourceId;
        createUserNotification(user, NotificationType.PAYMENT_FAILED,
                "Subscription Renewal Failed", msg, dedup);
        enqueueBillingEmail(user, EmailType.BILLING_PAYMENT_FAILED, resourceId,
                "Action Required: StandNote Payment Failed",
                msg + (reason != null && !reason.isBlank() ? " Reason: " + reason : ""),
                "email_pay_fail_" + resourceId);
    }

    public void notifySubscriptionCancelled(User user, UUID subscriptionId, String planName, Instant endsAt) {
        String msg = endsAt != null
                ? String.format("AutoPay for %s has been cancelled. Access remains active until %s.", planName, endsAt)
                : String.format("Your %s subscription has been cancelled.", planName);
        createUserNotification(user, NotificationType.SUBSCRIPTION_CANCELLED,
                "AutoPay Cancelled", msg, "sub_cancel_" + subscriptionId);
        enqueueBillingEmail(user, EmailType.BILLING_SUBSCRIPTION_CANCELLED, subscriptionId,
                "StandNote AutoPay Cancelled", msg, "email_sub_cancel_" + subscriptionId);
    }

    public void notifyStorageWarning(
            User user,
            UUID usageId,
            Instant periodStart,
            int thresholdPct,
            String planName
    ) {
        String dedup = "storage_warn_" + usageId + "_" + periodStart.getEpochSecond() + "_" + thresholdPct;
        String msg = String.format(
                "Your %s workspace has reached %d%% of its cloud storage limit. Free up recordings or upgrade your plan.",
                planName, thresholdPct);
        createUserNotification(user, NotificationType.STORAGE_WARNING,
                "Storage " + thresholdPct + "% Full", msg, dedup);
        enqueueBillingEmail(user, EmailType.BILLING_STORAGE_WARNING, usageId,
                "StandNote Storage Alert (" + thresholdPct + "% Used)", msg, "email_" + dedup);
    }

    private void createUserNotification(
            User user,
            NotificationType type,
            String title,
            String message,
            String dedupKey
    ) {
        Organization primaryOrg = organizationMemberRepository
                .findAllByUserIdWithOrganization(user.getId(), org.springframework.data.domain.PageRequest.of(0, 1))
                .stream()
                .map(m -> m.getOrganization())
                .findFirst()
                .orElse(null);

        if (primaryOrg == null) {
            return;
        }
        notificationService.createNotificationIfNotExists(
                user, primaryOrg, null, type, title, message, dedupKey);
    }

    private void enqueueBillingEmail(
            User user,
            EmailType emailType,
            UUID resourceId,
            String subject,
            String bodyText,
            String idempotencyKey
    ) {
        try {
            String json = objectMapper.writeValueAsString(Map.of(
                    "fullName", user.getFullName() != null ? user.getFullName() : "there",
                    "subject", subject,
                    "bodyText", bodyText
            ));
            emailOutboxService.enqueueEmail(
                    emailType,
                    user.getEmail(),
                    emailType.name(),
                    resourceId,
                    json,
                    idempotencyKey
            );
        } catch (Exception ex) {
            log.warn("Failed to enqueue billing email type={} for user={}: {}",
                    emailType, user.getId(), ex.getMessage());
        }
    }

    private String formatInr(long paise) {
        long rupees = paise / 100;
        return "INR " + rupees;
    }
}
