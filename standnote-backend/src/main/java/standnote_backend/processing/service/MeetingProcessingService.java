package standnote_backend.processing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.notification.enums.NotificationType;
import standnote_backend.notification.service.NotificationService;
import standnote_backend.processing.dto.MeetingProcessingStatusResponseDto;
import standnote_backend.processing.dto.ProcessingJobResponseDto;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.processing.enums.MeetingProcessingStatus;
import standnote_backend.processing.enums.ProcessingJobStatus;
import standnote_backend.processing.enums.ProcessingJobType;
import standnote_backend.processing.repository.ProcessingJobRepository;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.enums.RecordingStatus;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.repository.UserRepository;
import standnote_backend.service.TenantSecurityService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MeetingProcessingService {

    private final ProcessingJobService jobService;
    private final ProcessingJobRepository jobRepository;
    private final MeetingRepository meetingRepository;
    private final RecordingSessionRepository recordingSessionRepository;
    private final UserRepository userRepository;
    private final TenantSecurityService tenantSecurityService;
    private final NotificationService notificationService;

    /**
     * Enqueues a durable TRANSCRIBE_AUDIO job after an audio upload is verified.
     * Idempotent per (recordingId, checksumSha256).
     */
    @Transactional
    public ProcessingJob enqueueTranscriptionForUploadedRecording(
            RecordingSession session,
            UUID triggeredByUserId,
            String checksumSha256
    ) {
        User triggeredBy = triggeredByUserId != null
                ? userRepository.findById(triggeredByUserId).orElse(session.getCreatedBy())
                : session.getCreatedBy();

        String audioVersion = (checksumSha256 != null && !checksumSha256.isBlank())
                ? checksumSha256.substring(0, Math.min(16, checksumSha256.length()))
                : "v1";
        String idempotencyKey = "transcription:" + session.getId() + ":" + audioVersion;

        return jobService.createJobIfNotExists(
                session.getOrganization(),
                session.getMeeting(),
                session,
                triggeredBy,
                ProcessingJobType.TRANSCRIBE_AUDIO,
                idempotencyKey
        );
    }

    /**
     * Advances the backend-owned pipeline after a job completes.
     */
    @Transactional
    public void onJobCompleted(ProcessingJob completedJob) {
        UUID meetingId = completedJob.getMeeting().getId();
        List<ProcessingJob> jobs = jobRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);

        switch (completedJob.getJobType()) {
            case TRANSCRIBE_AUDIO -> {
                // Wait if another recording in this meeting is still actively recording/uploading
                boolean awaitingMoreAudio = recordingSessionRepository.existsByMeetingIdAndStatusIn(
                        meetingId, List.of(RecordingStatus.CREATED, RecordingStatus.RECORDING, RecordingStatus.UPLOADING));
                if (awaitingMoreAudio) {
                    return;
                }

                // Wait if another TRANSCRIBE_AUDIO job for this meeting is still pending/processing
                boolean transcriptionInFlight = jobs.stream().anyMatch(j ->
                        j.getJobType() == ProcessingJobType.TRANSCRIBE_AUDIO
                                && !j.getId().equals(completedJob.getId())
                                && (j.getStatus() == ProcessingJobStatus.PENDING
                                || j.getStatus() == ProcessingJobStatus.PROCESSING
                                || j.getStatus() == ProcessingJobStatus.RETRY_SCHEDULED));
                if (transcriptionInFlight) {
                    return;
                }

                long completedCount = jobs.stream()
                        .filter(j -> j.getJobType() == ProcessingJobType.TRANSCRIBE_AUDIO
                                && j.getStatus() == ProcessingJobStatus.COMPLETED)
                        .count();

                jobService.createJobIfNotExists(
                        completedJob.getOrganization(),
                        completedJob.getMeeting(),
                        null,
                        completedJob.getTriggeredBy(),
                        ProcessingJobType.GENERATE_MEETING_SUMMARY,
                        "summary:" + meetingId + ":txcount-" + completedCount
                );
            }
            case GENERATE_MEETING_SUMMARY -> {
                long summaryCount = jobs.stream()
                        .filter(j -> j.getJobType() == ProcessingJobType.GENERATE_MEETING_SUMMARY
                                && j.getStatus() == ProcessingJobStatus.COMPLETED)
                        .count();

                jobService.createJobIfNotExists(
                        completedJob.getOrganization(),
                        completedJob.getMeeting(),
                        null,
                        completedJob.getTriggeredBy(),
                        ProcessingJobType.EXTRACT_OUTCOMES,
                        "outcomes:" + meetingId + ":sum-" + summaryCount
                );
            }
            case EXTRACT_OUTCOMES -> {
                long outcomesCount = jobs.stream()
                        .filter(j -> j.getJobType() == ProcessingJobType.EXTRACT_OUTCOMES
                                && j.getStatus() == ProcessingJobStatus.COMPLETED)
                        .count();

                jobService.createJobIfNotExists(
                        completedJob.getOrganization(),
                        completedJob.getMeeting(),
                        null,
                        completedJob.getTriggeredBy(),
                        ProcessingJobType.FINALIZE_MEETING_PROCESSING,
                        "finalize:" + meetingId + ":out-" + outcomesCount
                );
            }
            case FINALIZE_MEETING_PROCESSING -> {
                User recipient = completedJob.getTriggeredBy() != null
                        ? completedJob.getTriggeredBy()
                        : completedJob.getMeeting().getCreatedBy();
                String meetingTitle = completedJob.getMeeting().getTitle();
                notificationService.createNotificationIfNotExists(
                        recipient,
                        completedJob.getOrganization(),
                        completedJob.getMeeting(),
                        NotificationType.MEETING_PROCESSING_COMPLETED,
                        "Meeting notes ready",
                        "AI notes, decisions, and action items are ready for \"" + meetingTitle + "\".",
                        "notification:" + recipient.getId() + ":" + meetingId + ":COMPLETED:" + completedJob.getIdempotencyKey()
                );
            }
        }
    }

    @Transactional
    public void onJobTerminallyFailed(ProcessingJob failedJob) {
        UUID meetingId = failedJob.getMeeting().getId();
        User recipient = failedJob.getTriggeredBy() != null
                ? failedJob.getTriggeredBy()
                : failedJob.getMeeting().getCreatedBy();

        NotificationType type = switch (failedJob.getJobType()) {
            case TRANSCRIBE_AUDIO -> NotificationType.TRANSCRIPTION_FAILED;
            case GENERATE_MEETING_SUMMARY -> NotificationType.SUMMARY_GENERATION_FAILED;
            default -> NotificationType.MEETING_PROCESSING_FAILED;
        };

        notificationService.createNotificationIfNotExists(
                recipient,
                failedJob.getOrganization(),
                failedJob.getMeeting(),
                type,
                "Meeting processing failed",
                "We couldn't finish generating notes for \"" + failedJob.getMeeting().getTitle()
                        + "\". Your recording is still available to retry.",
                "notification:" + recipient.getId() + ":" + meetingId + ":FAILED:" + failedJob.getId()
        );
    }

    @Transactional(readOnly = true)
    public MeetingProcessingStatusResponseDto getProcessingStatus(UUID meetingId, UUID currentUserId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));
        tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);

        List<ProcessingJob> jobs = jobRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);
        if (jobs.isEmpty()) {
            boolean awaiting = recordingSessionRepository.existsByMeetingIdAndStatusIn(
                    meetingId, List.of(RecordingStatus.CREATED, RecordingStatus.RECORDING, RecordingStatus.UPLOADING));
            return MeetingProcessingStatusResponseDto.builder()
                    .meetingId(meetingId)
                    .status(awaiting ? MeetingProcessingStatus.AWAITING_AUDIO : MeetingProcessingStatus.NOT_STARTED)
                    .currentStage(awaiting ? "AWAITING_AUDIO" : "NOT_STARTED")
                    .completedStages(List.of())
                    .failedStages(List.of())
                    .retryAvailable(false)
                    .partialReport(false)
                    .build();
        }

        Set<String> completedStages = new LinkedHashSet<>();
        Set<String> failedStages = new LinkedHashSet<>();
        String lastErrorMessage = null;
        ProcessingJob activeJob = null;

        for (ProcessingJob job : jobs) {
            if (job.getStatus() == ProcessingJobStatus.COMPLETED) {
                completedStages.add(job.getJobType().name());
            } else if (job.getStatus() == ProcessingJobStatus.FAILED) {
                failedStages.add(job.getJobType().name());
                lastErrorMessage = job.getLastErrorMessage();
            } else if (job.getStatus() == ProcessingJobStatus.PROCESSING
                    || job.getStatus() == ProcessingJobStatus.PENDING
                    || job.getStatus() == ProcessingJobStatus.RETRY_SCHEDULED) {
                activeJob = job;
            }
        }

        boolean retryAvailable = !failedStages.isEmpty();
        boolean hasFinalized = completedStages.contains(ProcessingJobType.FINALIZE_MEETING_PROCESSING.name());
        boolean partialReport = hasFinalized && !failedStages.isEmpty();

        MeetingProcessingStatus status;
        String currentStage;
        if (activeJob != null) {
            currentStage = activeJob.getJobType().name();
            status = switch (activeJob.getJobType()) {
                case TRANSCRIBE_AUDIO -> activeJob.getStatus() == ProcessingJobStatus.PENDING
                        ? MeetingProcessingStatus.QUEUED
                        : MeetingProcessingStatus.TRANSCRIBING;
                case GENERATE_MEETING_SUMMARY -> MeetingProcessingStatus.GENERATING_SUMMARY;
                case EXTRACT_OUTCOMES, FINALIZE_MEETING_PROCESSING -> MeetingProcessingStatus.EXTRACTING_INSIGHTS;
            };
        } else if (hasFinalized) {
            status = partialReport ? MeetingProcessingStatus.PARTIALLY_COMPLETED : MeetingProcessingStatus.COMPLETED;
            currentStage = "COMPLETED";
        } else if (!failedStages.isEmpty()) {
            status = MeetingProcessingStatus.FAILED;
            currentStage = "FAILED";
        } else {
            status = MeetingProcessingStatus.NOT_STARTED;
            currentStage = "NOT_STARTED";
        }

        return MeetingProcessingStatusResponseDto.builder()
                .meetingId(meetingId)
                .status(status)
                .currentStage(currentStage)
                .completedStages(new ArrayList<>(completedStages))
                .failedStages(new ArrayList<>(failedStages))
                .retryAvailable(retryAvailable)
                .partialReport(partialReport)
                .lastErrorMessage(lastErrorMessage)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ProcessingJobResponseDto> listJobsForMeeting(UUID meetingId, UUID currentUserId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));
        tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);

        return jobRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId)
                .stream()
                .map(ProcessingJobResponseDto::from)
                .toList();
    }

    @Transactional
    public MeetingProcessingStatusResponseDto retryFailedJobs(UUID meetingId, UUID currentUserId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));
        OrganizationMember member = tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot retry processing");
        }

        List<ProcessingJob> failedJobs = jobRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId)
                .stream()
                .filter(j -> j.getStatus() == ProcessingJobStatus.FAILED)
                .toList();

        if (failedJobs.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "No failed processing jobs are available to retry");
        }

        for (ProcessingJob job : failedJobs) {
            jobService.retryTerminalJob(job.getId());
        }

        return getProcessingStatus(meetingId, currentUserId);
    }

    @Transactional
    public MeetingProcessingStatusResponseDto cancelPendingJobs(UUID meetingId, UUID currentUserId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));
        OrganizationMember member = tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot cancel processing");
        }

        jobService.cancelPendingJobsForMeeting(meetingId);
        return getProcessingStatus(meetingId, currentUserId);
    }
}
