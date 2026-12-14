package standnote_backend.transcription.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.exception.ApiException;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.service.TenantSecurityService;
import standnote_backend.storage.repository.AudioAssetRepository;
import standnote_backend.transcription.config.TranscriptionProperties;
import standnote_backend.transcription.dto.StartTranscriptionRequestDto;
import standnote_backend.transcription.dto.TranscriptSegmentResponseDto;
import standnote_backend.transcription.dto.TranscriptionResponseDto;
import standnote_backend.transcription.entity.TranscriptSegment;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;
import standnote_backend.transcription.repository.TranscriptSegmentRepository;
import standnote_backend.transcription.repository.TranscriptionRepository;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TranscriptionService {

    private final TranscriptionRepository transcriptionRepository;
    private final TranscriptSegmentRepository transcriptSegmentRepository;
    private final RecordingSessionRepository recordingSessionRepository;
    private final AudioAssetRepository audioAssetRepository;
    private final TenantSecurityService tenantSecurityService;
    private final TranscriptionProperties transcriptionProperties;
    private final TranscriptionStateService transcriptionStateService;
    private final TranscriptionAsyncProcessor transcriptionAsyncProcessor;

    /**
     * Initiates asynchronous speech-to-text transcription for an uploaded recording session.
     * Enforces tenant isolation, audio presence verification, and duplicate active job prevention.
     */
    @Transactional
    public TranscriptionResponseDto startTranscription(UUID recordingId, UUID currentUserId, StartTranscriptionRequestDto request) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot initiate transcription");
        }

        if (!audioAssetRepository.existsByRecordingSessionId(recordingId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Recording session does not have an uploaded audio asset");
        }

        boolean activeExists = transcriptionRepository.existsByRecordingSessionIdAndStatusIn(
                recordingId, List.of(TranscriptionStatus.PENDING, TranscriptionStatus.PROCESSING));
        if (activeExists) {
            throw new ApiException(HttpStatus.CONFLICT, "A transcription is already pending or in progress for this recording session");
        }

        String provider = transcriptionProperties.getProvider() != null ? transcriptionProperties.getProvider() : "OPENAI_WHISPER";
        String model = (transcriptionProperties.getOpenai() != null && transcriptionProperties.getOpenai().getModel() != null)
                ? transcriptionProperties.getOpenai().getModel()
                : "whisper-1";

        Transcription transcription = Transcription.builder()
                .recordingSession(session)
                .status(TranscriptionStatus.PENDING)
                .provider(provider)
                .model(model)
                .language(request != null ? request.getLanguage() : null)
                .build();

        transcription = transcriptionRepository.saveAndFlush(transcription);
        log.info("Created transcription job id={} for recordingSessionId={}", transcription.getId(), recordingId);

        String prompt = request != null ? request.getPrompt() : null;
        transcriptionAsyncProcessor.processTranscriptionAsync(transcription.getId(), prompt);

        return TranscriptionResponseDto.fromEntity(transcription);
    }

    /**
     * Retries a previously failed or cancelled transcription job.
     */
    public TranscriptionResponseDto retryTranscription(UUID transcriptionId, UUID currentUserId) {
        Transcription transcription = transcriptionRepository.findByIdWithDetails(transcriptionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transcription not found"));

        UUID orgId = transcription.getRecordingSession().getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot retry transcription");
        }

        if (transcription.getStatus() == TranscriptionStatus.PENDING || transcription.getStatus() == TranscriptionStatus.PROCESSING) {
            throw new ApiException(HttpStatus.CONFLICT, "Transcription is currently active and cannot be retried");
        }

        if (transcription.getStatus() == TranscriptionStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Transcription is already completed and does not require retry");
        }

        transcription = transcriptionStateService.resetForRetry(transcriptionId);
        log.info("Reset transcription job id={} for retry", transcriptionId);

        transcriptionAsyncProcessor.processTranscriptionAsync(transcription.getId(), null);

        return TranscriptionResponseDto.fromEntity(transcription);
    }

    /**
     * Lists historical transcription attempts for a recording session.
     */
    @Transactional(readOnly = true)
    public List<TranscriptionResponseDto> listTranscriptionsForRecording(UUID recordingId, UUID currentUserId) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        tenantSecurityService.requireMembership(session.getOrganization().getId(), currentUserId);

        return transcriptionRepository.findByRecordingSessionIdOrderByCreatedAtDesc(recordingId)
                .stream()
                .map(TranscriptionResponseDto::fromEntity)
                .toList();
    }

    /**
     * Retrieves single transcription metadata and full aggregated text.
     */
    @Transactional(readOnly = true)
    public TranscriptionResponseDto getTranscriptionDetails(UUID transcriptionId, UUID currentUserId) {
        Transcription transcription = transcriptionRepository.findByIdWithDetails(transcriptionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transcription not found"));

        tenantSecurityService.requireMembership(transcription.getRecordingSession().getOrganization().getId(), currentUserId);

        return TranscriptionResponseDto.fromEntity(transcription);
    }

    /**
     * Returns paginated timestamped transcript segments for a transcription.
     */
    @Transactional(readOnly = true)
    public Page<TranscriptSegmentResponseDto> listSegments(UUID transcriptionId, UUID currentUserId, Pageable pageable) {
        Transcription transcription = transcriptionRepository.findByIdWithDetails(transcriptionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transcription not found"));

        tenantSecurityService.requireMembership(transcription.getRecordingSession().getOrganization().getId(), currentUserId);

        Page<TranscriptSegment> segmentPage = transcriptSegmentRepository.findByTranscriptionIdOrderBySequenceNumberAsc(transcriptionId, pageable);
        return segmentPage.map(TranscriptSegmentResponseDto::fromEntity);
    }
}

