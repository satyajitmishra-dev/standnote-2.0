package standnote_backend.processing.enums;

public enum ProcessingJobStatus {
    PENDING,
    PROCESSING,
    RETRY_SCHEDULED,
    COMPLETED,
    FAILED,
    CANCELLED;

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }

    public boolean canTransitionTo(ProcessingJobStatus next) {
        return switch (this) {
            case PENDING -> next == PROCESSING || next == CANCELLED;
            case RETRY_SCHEDULED -> next == PROCESSING || next == CANCELLED;
            case PROCESSING -> next == COMPLETED || next == RETRY_SCHEDULED || next == FAILED;
            case FAILED -> next == PENDING;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
