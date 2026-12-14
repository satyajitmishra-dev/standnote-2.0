package standnote_backend.summary.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.service.TenantSecurityService;
import standnote_backend.summary.config.SummaryProperties;
import standnote_backend.summary.dto.CreateSummaryRequestDto;
import standnote_backend.summary.dto.MeetingSummaryResponseDto;
import standnote_backend.summary.entity.MeetingSummary;
import standnote_backend.summary.enums.SummaryStatus;
import standnote_backend.summary.prompt.SummaryPromptBuilder;
import standnote_backend.summary.repository.MeetingSummaryRepository;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;
import standnote_backend.transcription.repository.TranscriptionRepository;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MeetingSummaryService {

    private final MeetingSummaryRepository summaryRepository;
    private final TranscriptionRepository transcriptionRepository;
    private final MeetingRepository meetingRepository;
    private final TenantSecurityService tenantSecurityService;
    private final SummaryProperties properties;
    private final SummaryPromptBuilder promptBuilder;
    private final SummaryStateService stateService;
    private final SummaryAsyncProcessor asyncProcessor;

    /**
     * Initiates asynchronous meeting summarization for a completed transcription.
     * Enforces tenant isolation, transcription completion check, and active duplicate prevention.
     */
    @Transactional
    public MeetingSummaryResponseDto createSummary(UUID transcriptionId, UUID currentUserId, CreateSummaryRequestDto request) {
        Transcription transcription = transcriptionRepository.findByIdWithDetails(transcriptionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transcription not found"));

        Meeting meeting = transcription.getRecordingSession().getMeeting();
        UUID orgId = meeting.getOrganization().getId();

        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot generate meeting summaries");
        }

        if (transcription.getStatus() != TranscriptionStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only completed transcriptions can be summarized (current status: " + transcription.getStatus() + ")");
        }

        if (transcription.getTranscriptText() == null || transcription.getTranscriptText().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Transcription has empty transcript text and cannot be summarized");
        }

        boolean activeExists = summaryRepository.existsByTranscriptionIdAndStatusIn(
                transcriptionId, List.of(SummaryStatus.PENDING, SummaryStatus.PROCESSING));
        if (activeExists) {
            throw new ApiException(HttpStatus.CONFLICT, "A summary generation is already in progress for this transcription");
        }

        int nextVersion = summaryRepository.findTopByMeetingIdOrderByVersionDesc(meeting.getId())
                .map(s -> s.getVersion() + 1)
                .orElse(1);

        String targetLanguage = (request != null && request.getLanguage() != null && !request.getLanguage().isBlank())
                ? request.getLanguage()
                : (transcription.getLanguage() != null && !transcription.getLanguage().isBlank() ? transcription.getLanguage() : "en");

        String providerName = (properties.getApiKey() != null && !properties.getApiKey().isBlank()) ? "GEMINI" : "MOCK_GEMINI";
        String modelName = properties.getModel() != null ? properties.getModel() : "gemini-3.5-flash-lite";

        MeetingSummary summary = MeetingSummary.builder()
                .meeting(meeting)
                .transcription(transcription)
                .version(nextVersion)
                .isCurrent(false)
                .status(SummaryStatus.PENDING)
                .provider(providerName)
                .modelName(modelName)
                .promptVersion(promptBuilder.getPromptVersion())
                .language(targetLanguage)
                .build();

        summary = summaryRepository.saveAndFlush(summary);
        log.info("Created summary generation job id={} (version={}) for meetingId={}", summary.getId(), nextVersion, meeting.getId());

        String customization = request != null ? request.getPromptCustomization() : null;
        asyncProcessor.processSummaryAsync(summary.getId(), customization);

        return MeetingSummaryResponseDto.fromEntity(summary);
    }

    /**
     * Retrieves the latest active or specific version summary for a meeting.
     */
    @Transactional(readOnly = true)
    public MeetingSummaryResponseDto getLatestMeetingSummary(UUID meetingId, UUID currentUserId, Integer version) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);

        MeetingSummary summary;
        if (version != null) {
            summary = summaryRepository.findByMeetingIdAndVersion(meetingId, version)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Summary version " + version + " not found for this meeting"));
        } else {
            summary = summaryRepository.findCurrentByMeetingIdWithDetails(meetingId)
                    .or(() -> summaryRepository.findTopByMeetingIdOrderByVersionDesc(meetingId))
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No summary found for this meeting"));
        }

        return MeetingSummaryResponseDto.fromEntity(summary);
    }

    /**
     * Retrieves specific summary by its ID.
     */
    @Transactional(readOnly = true)
    public MeetingSummaryResponseDto getSummaryById(UUID summaryId, UUID currentUserId) {
        MeetingSummary summary = summaryRepository.findByIdWithDetails(summaryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting summary not found"));

        tenantSecurityService.requireMembership(summary.getMeeting().getOrganization().getId(), currentUserId);

        return MeetingSummaryResponseDto.fromEntity(summary);
    }

    /**
     * Regenerates meeting intelligence, creating a new numbered version and preserving historical records.
     */
    @Transactional
    public MeetingSummaryResponseDto regenerateSummary(UUID summaryId, UUID currentUserId, CreateSummaryRequestDto request) {
        MeetingSummary existing = summaryRepository.findByIdWithDetails(summaryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting summary not found"));

        Meeting meeting = existing.getMeeting();
        UUID orgId = meeting.getOrganization().getId();

        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot regenerate summaries");
        }

        if (existing.getStatus() == SummaryStatus.PENDING || existing.getStatus() == SummaryStatus.PROCESSING) {
            throw new ApiException(HttpStatus.CONFLICT, "A summary generation is currently active and cannot be regenerated");
        }

        Transcription transcription = existing.getTranscription();
        if (transcription.getStatus() != TranscriptionStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Underlying transcription is not completed");
        }

        int nextVersion = summaryRepository.findTopByMeetingIdOrderByVersionDesc(meeting.getId())
                .map(s -> s.getVersion() + 1)
                .orElse(existing.getVersion() + 1);

        String targetLanguage = (request != null && request.getLanguage() != null && !request.getLanguage().isBlank())
                ? request.getLanguage()
                : existing.getLanguage();

        String providerName = (properties.getApiKey() != null && !properties.getApiKey().isBlank()) ? "GEMINI" : "MOCK_GEMINI";
        String modelName = properties.getModel() != null ? properties.getModel() : "gemini-3.5-flash-lite";

        MeetingSummary newSummary = MeetingSummary.builder()
                .meeting(meeting)
                .transcription(transcription)
                .version(nextVersion)
                .isCurrent(false)
                .status(SummaryStatus.PENDING)
                .provider(providerName)
                .modelName(modelName)
                .promptVersion(promptBuilder.getPromptVersion())
                .language(targetLanguage)
                .build();

        newSummary = summaryRepository.saveAndFlush(newSummary);
        log.info("Initialized regenerated summary id={} (version={}) for meetingId={}", newSummary.getId(), nextVersion, meeting.getId());

        String customization = request != null ? request.getPromptCustomization() : null;
        asyncProcessor.processSummaryAsync(newSummary.getId(), customization);

        return MeetingSummaryResponseDto.fromEntity(newSummary);
    }

    /**
     * Deletes a summary record safely. Promotes the next highest completed version to current if current is deleted.
     */
    public void deleteSummary(UUID summaryId, UUID currentUserId) {
        MeetingSummary summary = summaryRepository.findByIdWithDetails(summaryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting summary not found"));

        Meeting meeting = summary.getMeeting();
        UUID orgId = meeting.getOrganization().getId();

        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isMeetingCreator = meeting.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isMeetingCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to delete meeting summary");
        }

        stateService.deleteSummary(summaryId, meeting.getId());
    }
}

