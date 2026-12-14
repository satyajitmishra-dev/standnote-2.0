package standnote_backend.processing.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import standnote_backend.actionitem.dto.ExtractedOutcomesDto;
import standnote_backend.actionitem.entity.ActionExtractionJob;
import standnote_backend.actionitem.enums.ExtractionStatus;
import standnote_backend.actionitem.repository.ActionExtractionJobRepository;
import standnote_backend.actionitem.service.ActionExtractionAiService;
import standnote_backend.actionitem.service.ActionExtractionStateService;
import standnote_backend.billing.service.QuotaEnforcementService;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.storage.entity.AudioAsset;
import standnote_backend.storage.repository.AudioAssetRepository;
import standnote_backend.storage.service.AudioStorageService;
import standnote_backend.summary.config.SummaryProperties;
import standnote_backend.summary.entity.MeetingSummary;
import standnote_backend.summary.enums.SummaryStatus;
import standnote_backend.summary.prompt.SummaryPromptBuilder;
import standnote_backend.summary.provider.IntelligenceGenerationResult;
import standnote_backend.summary.repository.MeetingSummaryRepository;
import standnote_backend.summary.service.SummaryChunkingService;
import standnote_backend.summary.service.SummaryStateService;
import standnote_backend.transcription.config.TranscriptionProperties;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;
import standnote_backend.transcription.provider.TranscriptionOptions;
import standnote_backend.transcription.provider.TranscriptionResult;
import standnote_backend.transcription.repository.TranscriptionRepository;
import standnote_backend.transcription.service.AudioChunkingService;
import standnote_backend.transcription.service.AudioPreprocessingService;
import standnote_backend.transcription.service.TranscriptionStateService;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessingJobExecutionService {

    private final RecordingSessionRepository recordingSessionRepository;
    private final AudioAssetRepository audioAssetRepository;
    private final AudioStorageService audioStorageService;
    private final AudioPreprocessingService audioPreprocessingService;
    private final AudioChunkingService audioChunkingService;
    private final TranscriptionRepository transcriptionRepository;
    private final TranscriptionStateService transcriptionStateService;
    private final TranscriptionProperties transcriptionProperties;

    private final MeetingRepository meetingRepository;
    private final MeetingSummaryRepository summaryRepository;
    private final SummaryStateService summaryStateService;
    private final SummaryChunkingService summaryChunkingService;
    private final SummaryPromptBuilder summaryPromptBuilder;
    private final SummaryProperties summaryProperties;
    private final QuotaEnforcementService quotaEnforcementService;

    private final ActionExtractionJobRepository extractionJobRepository;
    private final ActionExtractionAiService actionExtractionAiService;
    private final ActionExtractionStateService actionExtractionStateService;

    /**
     * Executes the job's domain stage outside of any long-running DB transaction.
     */
    public void executeStage(ProcessingJob job) throws Exception {
        switch (job.getJobType()) {
            case TRANSCRIBE_AUDIO -> executeTranscription(job);
            case GENERATE_MEETING_SUMMARY -> executeSummaryGeneration(job);
            case EXTRACT_OUTCOMES -> executeOutcomeExtraction(job);
            case FINALIZE_MEETING_PROCESSING -> log.info(
                    "Finalizing meeting processing for meetingId={}, jobId={}",
                    job.getMeeting().getId(), job.getId()
            );
        }
    }

    private void executeTranscription(ProcessingJob job) throws Exception {
        if (job.getRecordingSession() == null) {
            throw new IllegalStateException("TRANSCRIBE_AUDIO job requires a recordingSession");
        }
        UUID recordingId = job.getRecordingSession().getId();

        // Idempotency: if a completed transcription already exists for this recording, reuse it.
        List<Transcription> existingList = transcriptionRepository
                .findByRecordingSessionIdOrderByCreatedAtDesc(recordingId);
        OptionalCompletedResult alreadyDone = findCompletedTranscription(existingList);
        if (alreadyDone != null) {
            log.info("Skipping transcription call; completed transcriptionId={} already exists for recordingId={}",
                    alreadyDone.transcription().getId(), recordingId);
            return;
        }

        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new IllegalStateException("Recording session not found: " + recordingId));
        AudioAsset audioAsset = audioAssetRepository.findByRecordingSessionId(recordingId)
                .orElseThrow(() -> new IllegalStateException("Audio asset not found for recording: " + recordingId));

        Transcription transcription;
        if (!existingList.isEmpty() && existingList.get(0).getStatus() != TranscriptionStatus.CANCELLED) {
            transcription = transcriptionStateService.resetForRetry(existingList.get(0).getId());
        } else {
            String provider = transcriptionProperties.getProvider() != null
                    ? transcriptionProperties.getProvider()
                    : "OPENAI_WHISPER";
            String model = (transcriptionProperties.getOpenai() != null
                    && transcriptionProperties.getOpenai().getModel() != null)
                    ? transcriptionProperties.getOpenai().getModel()
                    : "whisper-1";

            transcription = transcriptionRepository.saveAndFlush(Transcription.builder()
                    .recordingSession(session)
                    .status(TranscriptionStatus.PENDING)
                    .provider(provider)
                    .model(model)
                    .build());
        }

        UUID transcriptionId = transcription.getId();
        UUID orgId = job.getOrganization().getId();
        long estimatedSeconds = (session.getDurationSeconds() != null && session.getDurationSeconds() > 0)
                ? session.getDurationSeconds()
                : 60L;
        quotaEnforcementService.reserveTranscriptionAllowance(orgId, estimatedSeconds);

        try {
            transcriptionStateService.markProcessing(transcriptionId);
            TranscriptionOptions options = TranscriptionOptions.builder()
                    .language(transcription.getLanguage())
                    .build();

            try (InputStream rawStream = audioStorageService.getAudioStream(audioAsset.getObjectKey());
                 AudioPreprocessingService.PreparedAudio prepared = audioPreprocessingService.prepareForTranscription(
                         rawStream,
                         audioAsset.getFileSizeBytes(),
                         audioAsset.getOriginalFileName(),
                         audioAsset.getContentType()
                 )) {
                TranscriptionResult result = audioChunkingService.transcribeWithChunking(
                        prepared.stream(),
                        prepared.fileSizeBytes(),
                        prepared.fileName(),
                        prepared.contentType(),
                        options
                );
                transcriptionStateService.saveCompletedTranscription(transcriptionId, result);
                long actualSeconds = result.getDurationSeconds() != null && result.getDurationSeconds() > 0
                        ? Math.round(result.getDurationSeconds())
                        : estimatedSeconds;
                quotaEnforcementService.confirmTranscriptionUsage(orgId, estimatedSeconds, actualSeconds, true);
            }
        } catch (Exception ex) {
            quotaEnforcementService.releaseTranscriptionReservation(orgId, estimatedSeconds);
            transcriptionStateService.markFailed(transcriptionId, "TRANSCRIPTION_FAILED", ex.getMessage());
            throw ex;
        }
    }

    private void executeSummaryGeneration(ProcessingJob job) throws Exception {
        UUID meetingId = job.getMeeting().getId();
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalStateException("Meeting not found: " + meetingId));

        TranscriptAggregation aggregated = aggregateMeetingTranscripts(meetingId);
        if (aggregated == null) {
            throw new IllegalStateException("No completed transcription text found for meeting: " + meetingId);
        }

        int nextVersion = summaryRepository.findTopByMeetingIdOrderByVersionDesc(meetingId)
                .map(s -> s.getVersion() + 1)
                .orElse(1);

        String targetLanguage = (aggregated.latestTranscription().getLanguage() != null
                && !aggregated.latestTranscription().getLanguage().isBlank())
                ? aggregated.latestTranscription().getLanguage()
                : "en";

        String providerName = (summaryProperties.getApiKey() != null && !summaryProperties.getApiKey().isBlank())
                ? "GEMINI"
                : "MOCK_GEMINI";
        String modelName = summaryProperties.getModel() != null
                ? summaryProperties.getModel()
                : "gemini-2.5-flash";

        MeetingSummary summary = summaryRepository.saveAndFlush(MeetingSummary.builder()
                .meeting(meeting)
                .transcription(aggregated.latestTranscription())
                .version(nextVersion)
                .isCurrent(false)
                .status(SummaryStatus.PENDING)
                .provider(providerName)
                .modelName(modelName)
                .promptVersion(summaryPromptBuilder.getPromptVersion())
                .language(targetLanguage)
                .build());

        UUID summaryId = summary.getId();
        try {
            summaryStateService.markProcessing(summaryId);
            IntelligenceGenerationResult result = summaryChunkingService.processTranscript(
                    meeting.getTitle(),
                    aggregated.combinedText(),
                    targetLanguage,
                    null
            );
            summaryStateService.saveCompletedSummary(summaryId, meetingId, result);
        } catch (Exception ex) {
            summaryStateService.markFailed(summaryId, "SUMMARY_GENERATION_FAILED", ex.getMessage());
            throw ex;
        }
    }

    private void executeOutcomeExtraction(ProcessingJob job) throws Exception {
        UUID meetingId = job.getMeeting().getId();
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalStateException("Meeting not found: " + meetingId));

        TranscriptAggregation aggregated = aggregateMeetingTranscripts(meetingId);
        if (aggregated == null) {
            throw new IllegalStateException("No completed transcription text found for meeting: " + meetingId);
        }

        String executiveSummary = summaryRepository.findCurrentByMeetingIdWithDetails(meetingId)
                .or(() -> summaryRepository.findTopByMeetingIdOrderByVersionDesc(meetingId))
                .filter(s -> s.getStatus() == SummaryStatus.COMPLETED)
                .map(MeetingSummary::getExecutiveSummary)
                .orElse(null);

        UUID actorUserId = job.getTriggeredBy() != null
                ? job.getTriggeredBy().getId()
                : meeting.getCreatedBy().getId();

        ActionExtractionJob extractionJob = extractionJobRepository.saveAndFlush(
                ActionExtractionJob.builder()
                        .meeting(meeting)
                        .status(ExtractionStatus.PENDING)
                        .build()
        );

        UUID extractionJobId = extractionJob.getId();
        try {
            actionExtractionStateService.markProcessing(extractionJobId);
            ExtractedOutcomesDto outcomes = actionExtractionAiService.extractOutcomes(
                    meeting.getTitle(),
                    aggregated.combinedText(),
                    executiveSummary
            );
            actionExtractionStateService.persistExtractedOutcomes(
                    extractionJobId,
                    meetingId,
                    actorUserId,
                    aggregated.latestTranscription().getId(),
                    outcomes
            );
        } catch (Exception ex) {
            actionExtractionStateService.markFailed(extractionJobId, "OUTCOME_EXTRACTION_FAILED", ex.getMessage());
            throw ex;
        }
    }

    private TranscriptAggregation aggregateMeetingTranscripts(UUID meetingId) {
        List<RecordingSession> sessionsDesc = recordingSessionRepository
                .findByMeetingIdOrderByCreatedAtDesc(meetingId);

        List<String> parts = new ArrayList<>();
        Transcription latestCompleted = null;

        // Iterate oldest-to-newest so multi-recording transcripts are combined chronologically.
        for (int i = sessionsDesc.size() - 1; i >= 0; i--) {
            RecordingSession session = sessionsDesc.get(i);
            List<Transcription> transcriptions = transcriptionRepository
                    .findByRecordingSessionIdOrderByCreatedAtDesc(session.getId());
            OptionalCompletedResult completed = findCompletedTranscription(transcriptions);
            if (completed != null) {
                parts.add(completed.transcription().getTranscriptText().trim());
                latestCompleted = completed.transcription();
            }
        }

        if (latestCompleted == null || parts.isEmpty()) {
            return null;
        }
        return new TranscriptAggregation(latestCompleted, String.join("\n\n", parts));
    }

    private static OptionalCompletedResult findCompletedTranscription(List<Transcription> list) {
        for (Transcription t : list) {
            if (t.getStatus() == TranscriptionStatus.COMPLETED
                    && t.getTranscriptText() != null
                    && !t.getTranscriptText().isBlank()) {
                return new OptionalCompletedResult(t);
            }
        }
        return null;
    }

    private record OptionalCompletedResult(Transcription transcription) {}

    private record TranscriptAggregation(Transcription latestTranscription, String combinedText) {}
}
