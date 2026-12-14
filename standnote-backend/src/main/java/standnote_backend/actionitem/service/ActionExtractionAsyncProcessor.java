package standnote_backend.actionitem.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import standnote_backend.actionitem.dto.ExtractedOutcomesDto;
import standnote_backend.actionitem.exception.ActionItemException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.summary.entity.MeetingSummary;
import standnote_backend.summary.enums.SummaryStatus;
import standnote_backend.summary.exception.SummaryException;
import standnote_backend.summary.repository.MeetingSummaryRepository;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;
import standnote_backend.transcription.repository.TranscriptionRepository;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActionExtractionAsyncProcessor {

    private final MeetingRepository meetingRepository;
    private final RecordingSessionRepository recordingSessionRepository;
    private final TranscriptionRepository transcriptionRepository;
    private final MeetingSummaryRepository summaryRepository;
    private final ActionExtractionAiService aiService;
    private final ActionExtractionStateService stateService;

    @Async("summaryTaskExecutor")
    public void processExtractionAsync(UUID jobId, UUID meetingId, UUID currentUserId) {
        log.info("Starting asynchronous action extraction for jobId={}, meetingId={}", jobId, meetingId);

        try {
            stateService.markProcessing(jobId);

            Meeting meeting = meetingRepository.findById(meetingId)
                    .orElseThrow(() -> new ActionItemException("MEETING_NOT_FOUND", "Meeting not found: " + meetingId));

            // Find recording sessions and completed transcription for this meeting
            List<RecordingSession> sessions = recordingSessionRepository.findByMeetingIdOrderByCreatedAtDesc(meetingId);
            Transcription completedTranscription = null;

            for (RecordingSession session : sessions) {
                List<Transcription> transcriptions = transcriptionRepository.findByRecordingSessionIdOrderByCreatedAtDesc(session.getId());
                for (Transcription t : transcriptions) {
                    if (t.getStatus() == TranscriptionStatus.COMPLETED && t.getTranscriptText() != null && !t.getTranscriptText().isBlank()) {
                        completedTranscription = t;
                        break;
                    }
                }
                if (completedTranscription != null) break;
            }

            if (completedTranscription == null) {
                throw new ActionItemException("NO_COMPLETED_TRANSCRIPTION", "No completed transcription found for meeting: " + meetingId);
            }

            // Find latest meeting summary for supplementary context if available
            String executiveSummary = summaryRepository.findCurrentByMeetingIdWithDetails(meetingId)
                    .or(() -> summaryRepository.findTopByMeetingIdOrderByVersionDesc(meetingId))
                    .filter(s -> s.getStatus() == SummaryStatus.COMPLETED)
                    .map(MeetingSummary::getExecutiveSummary)
                    .orElse(null);

            log.info("Invoking AI extraction service for meetingId='{}', transcriptLength={}",
                    meetingId, completedTranscription.getTranscriptText().length());

            ExtractedOutcomesDto outcomes = aiService.extractOutcomes(
                    meeting.getTitle(),
                    completedTranscription.getTranscriptText(),
                    executiveSummary
            );

            stateService.persistExtractedOutcomes(
                    jobId,
                    meetingId,
                    currentUserId,
                    completedTranscription.getId(),
                    outcomes
            );

            log.info("Completed asynchronous action extraction for jobId={}, meetingId={}", jobId, meetingId);

        } catch (SummaryException ex) {
            log.error("AI service error during extraction for jobId={}: code={}, message={}",
                    jobId, ex.getErrorCode(), ex.getMessage());
            stateService.markFailed(jobId, ex.getErrorCode(), ex.getMessage());
        } catch (ActionItemException ex) {
            log.error("Domain validation error during extraction for jobId={}: code={}, message={}",
                    jobId, ex.getErrorCode(), ex.getMessage());
            stateService.markFailed(jobId, ex.getErrorCode(), ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected error during extraction for jobId={}: {}", jobId, ex.getMessage(), ex);
            stateService.markFailed(jobId, "INTERNAL_EXTRACTION_ERROR", ex.getMessage());
        }
    }
}

