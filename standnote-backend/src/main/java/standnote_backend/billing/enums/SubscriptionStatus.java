package standnote_backend.billing.enums;

public enum SubscriptionStatus {
    FREE,
    PENDING_PAYMENT,
    PENDING_AUTHORIZATION,
    ACTIVE,
    PAST_DUE,
    CANCEL_AT_PERIOD_END,
    EXPIRED,
    CANCELLED,
    FAILED
}
