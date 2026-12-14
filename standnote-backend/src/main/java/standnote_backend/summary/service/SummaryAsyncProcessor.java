package standnote_backend.summary.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import standnote_backend.summary.entity.MeetingSummary;
import standnote_backend.summary.exception.SummaryException;
import standnote_backend.summary.provider.IntelligenceGenerationResult;
import standnote_backend.summary.repository.MeetingSummaryRepository;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SummaryAsyncProcessor {

    private final MeetingSummaryRepository summaryRepository;
    private final SummaryStateService stateService;
    private final SummaryChunkingService chunkingService;

    @Async("summaryTaskExecutor")
    public void processSummaryAsync(UUID summaryId, String customization) {
        log.info("Starting asynchronous meeting summary generation for summaryId={}", summaryId);

        try {
            stateService.markProcessing(summaryId);

            MeetingSummary summary = summaryRepository.findByIdWithDetails(summaryId)
                    .orElseThrow(() -> new SummaryException("SUMMARY_NOT_FOUND", "Meeting summary not found: " + summaryId));

            UUID meetingId = summary.getMeeting().getId();
            String meetingTitle = summary.getMeeting().getTitle();
            String language = summary.getLanguage();
            String transcriptText = summary.getTranscription().getTranscriptText();

            if (transcriptText == null || transcriptText.isBlank()) {
                throw new SummaryException("EMPTY_TRANSCRIPT", "Transcription has no transcript text for summary generation");
            }

            log.info("Processing meeting summary intelligence for meetingId={}, title='{}', lang={}",
                    meetingId, meetingTitle, language);

            IntelligenceGenerationResult result = chunkingService.processTranscript(
                    meetingTitle,
                    transcriptText,
                    language,
                    customization
            );

            stateService.saveCompletedSummary(summaryId, meetingId, result);
            log.info("Successfully completed asynchronous summary generation for summaryId={}", summaryId);

        } catch (SummaryException ex) {
            log.error("Summary domain failure for summaryId={}: code={}, message={}",
                    summaryId, ex.getErrorCode(), ex.getMessage());
            stateService.markFailed(summaryId, ex.getErrorCode(), ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected error during summary processing for summaryId={}: {}",
                    summaryId, ex.getMessage(), ex);
            stateService.markFailed(summaryId, "INTERNAL_SUMMARY_ERROR", ex.getMessage());
        }
    }
}

