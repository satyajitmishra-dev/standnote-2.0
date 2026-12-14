package standnote_backend.email.enums;

public enum EmailDeliveryStatus {
    QUEUED,
    SENDING,
    ACCEPTED_BY_PROVIDER,
    RETRY_SCHEDULED,
    FAILED,
    CANCELLED;

    public boolean canTransitionTo(EmailDeliveryStatus next) {
        return switch (this) {
            case QUEUED -> next == SENDING || next == CANCELLED;
            case RETRY_SCHEDULED -> next == SENDING || next == CANCELLED;
            case SENDING -> next == ACCEPTED_BY_PROVIDER || next == RETRY_SCHEDULED || next == FAILED;
            case ACCEPTED_BY_PROVIDER, FAILED, CANCELLED -> false;
        };
    }
}
