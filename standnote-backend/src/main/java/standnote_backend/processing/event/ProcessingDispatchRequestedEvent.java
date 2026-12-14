package standnote_backend.processing.event;

/**
 * Published after creating/retrying background processing jobs so the scheduler wakes up
 * immediately upon transaction commit rather than waiting for the next polling interval.
 */
public record ProcessingDispatchRequestedEvent(String reason) {}
