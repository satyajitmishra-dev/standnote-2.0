package standnote_backend.processing.enums;

public enum MeetingProcessingStatus {
    NOT_STARTED,
    AWAITING_AUDIO,
    QUEUED,
    TRANSCRIBING,
    GENERATING_SUMMARY,
    EXTRACTING_INSIGHTS,
    COMPLETED,
    PARTIALLY_COMPLETED,
    FAILED
}
