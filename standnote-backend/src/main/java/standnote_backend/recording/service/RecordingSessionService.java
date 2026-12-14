package standnote_backend.recording.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.service.QuotaEnforcementService;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.enums.MeetingStatus;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.recording.dto.RecordingSessionResponseDto;
import standnote_backend.recording.dto.UpdateRecordingStatusRequestDto;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.enums.RecordingStatus;
import standnote_backend.recording.exception.InvalidRecordingLifecycleException;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.repository.UserRepository;
import standnote_backend.service.TenantSecurityService;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecordingSessionService {

    private final RecordingSessionRepository recordingSessionRepository;
    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final TenantSecurityService tenantSecurityService;
    private final QuotaEnforcementService quotaEnforcementService;

    /**
     * Initializes a new recording session under the specified meeting.
     * Recording must not start automatically; session begins in CREATED state.
     * Prevents duplicate active sessions (CREATED or RECORDING) for the same meeting.
     */
    @Transactional
    public RecordingSessionResponseDto createRecordingSession(UUID organizationId, UUID meetingId, UUID currentUserId) {
        // Enforce membership and non-viewer role
        tenantSecurityService.requireRole(organizationId, currentUserId,
                OrganizationRole.OWNER, OrganizationRole.ADMIN, OrganizationRole.MEMBER);

        Meeting meeting = meetingRepository.findByIdAndOrganizationId(meetingId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        if (meeting.getStatus() == MeetingStatus.COMPLETED || meeting.getStatus() == MeetingStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot record a meeting that is " + meeting.getStatus());
        }

        // Check for concurrent active recording sessions
        boolean hasActive = recordingSessionRepository.existsByMeetingIdAndStatusIn(
                meetingId, List.of(RecordingStatus.CREATED, RecordingStatus.RECORDING));
        if (hasActive) {
            throw new ApiException(HttpStatus.CONFLICT, "An active recording session already exists for this meeting");
        }

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Authenticated user not found"));

        RecordingSession session = RecordingSession.builder()
                .meeting(meeting)
                .organization(meeting.getOrganization())
                .createdBy(user)
                .status(RecordingStatus.CREATED)
                .build();

        RecordingSession savedSession = recordingSessionRepository.save(session);
        log.info("Recording session initialized: id={}, meetingId={}, orgId={}, createdBy={}",
                savedSession.getId(), meetingId, organizationId, currentUserId);

        return RecordingSessionResponseDto.fromEntity(savedSession);
    }

    /**
     * Starts an initialized recording session.
     * Idempotent: repeated requests return the active session.
     */
    @Transactional
    public RecordingSessionResponseDto startRecording(UUID recordingId, UUID currentUserId) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = session.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to start this recording");
        }

        // Idempotency: if already recording, return current state
        if (session.getStatus() == RecordingStatus.RECORDING) {
            return RecordingSessionResponseDto.fromEntity(session);
        }

        if (session.getStatus() != RecordingStatus.CREATED) {
            throw new InvalidRecordingLifecycleException("Cannot start recording from status " + session.getStatus());
        }
        quotaEnforcementService.enforceRecordingStartAllowed(orgId);

        Instant now = Instant.now();
        session.setStatus(RecordingStatus.RECORDING);
        session.setStartedAt(now);

        // Keep meeting lifecycle synchronized if meeting was still SCHEDULED
        Meeting meeting = session.getMeeting();
        if (meeting.getStatus() == MeetingStatus.SCHEDULED) {
            meeting.setStatus(MeetingStatus.IN_PROGRESS);
            if (meeting.getStartedAt() == null) {
                meeting.setStartedAt(now);
            }
            meetingRepository.save(meeting);
            log.info("Meeting automatically transitioned to IN_PROGRESS via recording start: meetingId={}", meeting.getId());
        }

        RecordingSession updatedSession = recordingSessionRepository.save(session);
        log.info("Recording started: id={}, startedAt={}", recordingId, now);

        return RecordingSessionResponseDto.fromEntity(updatedSession);
    }

    /**
     * Stops an active recording session and calculates server-verified duration.
     * Idempotent: repeated requests return the stopped session.
     */
    @Transactional
    public RecordingSessionResponseDto stopRecording(UUID recordingId, UUID currentUserId) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = session.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to stop this recording");
        }

        // Idempotency: if already stopped, return current state
        if (session.getStatus() == RecordingStatus.STOPPED) {
            return RecordingSessionResponseDto.fromEntity(session);
        }

        if (session.getStatus() != RecordingStatus.RECORDING) {
            throw new InvalidRecordingLifecycleException("Cannot stop recording from status " + session.getStatus());
        }

        Instant stopTime = Instant.now();
        session.setStoppedAt(stopTime);

        long duration = 0;
        if (session.getStartedAt() != null) {
            duration = Math.max(0, Duration.between(session.getStartedAt(), stopTime).toSeconds());
        }
        session.setDurationSeconds(duration);
        session.setStatus(RecordingStatus.STOPPED);

        RecordingSession updatedSession = recordingSessionRepository.save(session);
        log.info("Recording stopped: id={}, stoppedAt={}, durationSeconds={}", recordingId, stopTime, duration);

        return RecordingSessionResponseDto.fromEntity(updatedSession);
    }

    /**
     * Cancels an unstarted recording session (CREATED -> CANCELLED).
     */
    @Transactional
    public RecordingSessionResponseDto cancelRecording(UUID recordingId, UUID currentUserId) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = session.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to cancel this recording");
        }

        if (session.getStatus() == RecordingStatus.CANCELLED) {
            return RecordingSessionResponseDto.fromEntity(session);
        }

        if (session.getStatus() != RecordingStatus.CREATED) {
            throw new InvalidRecordingLifecycleException("Only sessions in CREATED state can be cancelled (current: " + session.getStatus() + ")");
        }

        session.setStatus(RecordingStatus.CANCELLED);
        RecordingSession updatedSession = recordingSessionRepository.save(session);
        log.info("Recording cancelled: id={}", recordingId);

        return RecordingSessionResponseDto.fromEntity(updatedSession);
    }

    /**
     * Manages upload and failure lifecycle transitions:
     *   STOPPED   -> UPLOADING
     *   UPLOADING -> UPLOADED (finalizes file metadata)
     *   RECORDING -> FAILED
     *   UPLOADING -> FAILED
     *   FAILED    -> UPLOADING (retry)
     */
    @Transactional
    public RecordingSessionResponseDto updateRecordingStatus(
            UUID recordingId,
            UUID currentUserId,
            UpdateRecordingStatusRequestDto request) {

        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = session.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to update recording status");
        }

        RecordingStatus currentStatus = session.getStatus();
        RecordingStatus targetStatus = request.getStatus();

        if (currentStatus == targetStatus) {
            return RecordingSessionResponseDto.fromEntity(session);
        }

        switch (currentStatus) {
            case STOPPED -> {
                if (targetStatus == RecordingStatus.UPLOADING) {
                    session.setStatus(RecordingStatus.UPLOADING);
                } else {
                    throw new InvalidRecordingLifecycleException(String.format("Invalid transition from STOPPED to %s (only UPLOADING is allowed)", targetStatus));
                }
            }
            case UPLOADING -> {
                if (targetStatus == RecordingStatus.UPLOADED) {
                    session.setStatus(RecordingStatus.UPLOADED);
                    if (request.getFileName() != null) session.setFileName(request.getFileName().trim());
                    if (request.getMimeType() != null) session.setMimeType(request.getMimeType().trim());
                    if (request.getFileSizeBytes() != null) session.setFileSizeBytes(request.getFileSizeBytes());
                } else if (targetStatus == RecordingStatus.FAILED) {
                    session.setStatus(RecordingStatus.FAILED);
                } else {
                    throw new InvalidRecordingLifecycleException(String.format("Invalid transition from UPLOADING to %s (only UPLOADED or FAILED is allowed)", targetStatus));
                }
            }
            case RECORDING -> {
                if (targetStatus == RecordingStatus.FAILED) {
                    session.setStatus(RecordingStatus.FAILED);
                } else {
                    throw new InvalidRecordingLifecycleException(String.format("Invalid transition from RECORDING to %s (use /stop to stop)", targetStatus));
                }
            }
            case FAILED -> {
                if (targetStatus == RecordingStatus.UPLOADING) {
                    session.setStatus(RecordingStatus.UPLOADING);
                } else {
                    throw new InvalidRecordingLifecycleException(String.format("Invalid transition from FAILED to %s (only retry to UPLOADING is allowed)", targetStatus));
                }
            }
            case UPLOADED -> throw new InvalidRecordingLifecycleException("Cannot transition out of terminal state UPLOADED");
            case CANCELLED -> throw new InvalidRecordingLifecycleException("Cannot transition out of terminal state CANCELLED");
            case CREATED -> throw new InvalidRecordingLifecycleException(String.format("Invalid transition from CREATED to %s (use /start or /cancel)", targetStatus));
        }

        RecordingSession updatedSession = recordingSessionRepository.save(session);
        log.info("Recording status transitioned from {} to {}: id={}", currentStatus, targetStatus, recordingId);

        return RecordingSessionResponseDto.fromEntity(updatedSession);
    }

    /**
     * Lists recording sessions for a meeting within the organization.
     */
    @Transactional(readOnly = true)
    public Page<RecordingSessionResponseDto> listRecordingsForMeeting(
            UUID organizationId,
            UUID meetingId,
            UUID currentUserId,
            Pageable pageable) {

        tenantSecurityService.requireMembership(organizationId, currentUserId);

        if (!meetingRepository.existsByIdAndOrganizationId(meetingId, organizationId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Meeting not found");
        }

        Page<RecordingSession> page = recordingSessionRepository.findByMeetingIdAndOrganizationIdWithCreator(
                meetingId, organizationId, pageable);

        return page.map(RecordingSessionResponseDto::fromEntity);
    }

    /**
     * Retrieves recording session details by recording ID.
     * Enforces organization boundary.
     */
    @Transactional(readOnly = true)
    public RecordingSessionResponseDto getRecordingDetails(UUID recordingId, UUID currentUserId) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        tenantSecurityService.requireMembership(session.getOrganization().getId(), currentUserId);

        return RecordingSessionResponseDto.fromEntity(session);
    }
}

