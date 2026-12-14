package standnote_backend.processing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.processing.config.ProcessingProperties;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.processing.enums.ProcessingJobStatus;
import standnote_backend.processing.enums.ProcessingJobType;
import standnote_backend.processing.repository.ProcessingJobRepository;
import standnote_backend.recording.entity.RecordingSession;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessingJobService {

    private final ProcessingJobRepository jobRepository;
    private final ProcessingProperties properties;

    /**
     * Creates a durable processing job idempotently in its own transaction boundary so
     * concurrent parallel siblings hitting the idempotency constraint never roll back a caller tx.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProcessingJob createJobIfNotExists(
            Organization organization,
            Meeting meeting,
            RecordingSession recordingSession,
            User triggeredBy,
            ProcessingJobType jobType,
            String idempotencyKey
    ) {
        Optional<ProcessingJob> existing = jobRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.debug("Reusing existing processing job id={} for idempotencyKey={}",
                    existing.get().getId(), idempotencyKey);
            return existing.get();
        }

        ProcessingJob job = ProcessingJob.builder()
                .organization(organization)
                .meeting(meeting)
                .recordingSession(recordingSession)
                .triggeredBy(triggeredBy)
                .jobType(jobType)
                .status(ProcessingJobStatus.PENDING)
                .attemptCount(0)
                .maxAttempts(properties.getJobMaxAttempts())
                .idempotencyKey(idempotencyKey)
                .availableAt(Instant.now())
                .claimVersion(0L)
                .build();

        try {
            ProcessingJob saved = jobRepository.saveAndFlush(job);
            log.info("Created durable processing job id={}, type={}, meetingId={}, key={}",
                    saved.getId(), jobType, meeting.getId(), idempotencyKey);
            return saved;
        } catch (DataIntegrityViolationException ex) {
            // Concurrent duplicate creation hit unique constraint uq_processing_jobs_idempotency_key
            return jobRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> ex);
        }
    }

    /**
     * Atomically claims up to {@code limit} eligible jobs using PostgreSQL
     * FOR UPDATE SKIP LOCKED. Releases DB locks immediately upon method return.
     */
    @Transactional
    public List<ProcessingJob> claimAvailableJobs(int limit, String leaseOwner) {
        if (limit <= 0) {
            return List.of();
        }

        Instant now = Instant.now();
        List<ProcessingJob> candidates = jobRepository.findAndLockClaimableJobs(now, limit);
        if (candidates.isEmpty()) {
            return List.of();
        }

        Instant leaseExpiry = now.plus(properties.getLeaseDuration());
        for (ProcessingJob job : candidates) {
            if (!job.getStatus().canTransitionTo(ProcessingJobStatus.PROCESSING)) {
                continue;
            }
            job.setStatus(ProcessingJobStatus.PROCESSING);
            job.setLeaseOwner(leaseOwner);
            job.setLeaseExpiresAt(leaseExpiry);
            job.setClaimVersion(job.getClaimVersion() + 1L);
            job.setAttemptCount(job.getAttemptCount() + 1);
            if (job.getStartedAt() == null) {
                job.setStartedAt(now);
            }
        }

        List<ProcessingJob> claimed = jobRepository.saveAllAndFlush(candidates);
        log.debug("Claimed {} processing job(s) for leaseOwner={}", claimed.size(), leaseOwner);
        return claimed;
    }

    @Transactional
    public boolean renewLease(UUID jobId, String leaseOwner, long expectedClaimVersion) {
        ProcessingJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null || !isOwnedBy(job, leaseOwner, expectedClaimVersion)) {
            return false;
        }
        job.setLeaseExpiresAt(Instant.now().plus(properties.getLeaseDuration()));
        jobRepository.saveAndFlush(job);
        return true;
    }

    /**
     * Marks a claimed job COMPLETED only if leaseOwner and claimVersion still match.
     */
    @Transactional
    public boolean markCompleted(UUID jobId, String leaseOwner, long expectedClaimVersion) {
        ProcessingJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null || !isOwnedBy(job, leaseOwner, expectedClaimVersion)) {
            log.warn("Skipped stale completion for jobId={}, owner={}, version={}",
                    jobId, leaseOwner, expectedClaimVersion);
            return false;
        }
        if (!job.getStatus().canTransitionTo(ProcessingJobStatus.COMPLETED)) {
            return false;
        }

        job.setStatus(ProcessingJobStatus.COMPLETED);
        job.setCompletedAt(Instant.now());
        job.setLeaseOwner(null);
        job.setLeaseExpiresAt(null);
        job.setLastErrorCode(null);
        job.setLastErrorMessage(null);
        jobRepository.saveAndFlush(job);
        return true;
    }

    /**
     * Marks a claimed job RETRY_SCHEDULED or terminal FAILED, verifying lease ownership.
     */
    @Transactional
    public boolean markFailure(
            UUID jobId,
            String leaseOwner,
            long expectedClaimVersion,
            String errorCode,
            String safeErrorMessage,
            boolean retryable,
            Instant nextAvailableAt
    ) {
        ProcessingJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null || !isOwnedBy(job, leaseOwner, expectedClaimVersion)) {
            log.warn("Skipped stale failure update for jobId={}, owner={}, version={}",
                    jobId, leaseOwner, expectedClaimVersion);
            return false;
        }

        boolean canRetry = retryable && job.getAttemptCount() < job.getMaxAttempts();
        ProcessingJobStatus nextStatus = canRetry
                ? ProcessingJobStatus.RETRY_SCHEDULED
                : ProcessingJobStatus.FAILED;

        if (!job.getStatus().canTransitionTo(nextStatus)) {
            return false;
        }

        job.setStatus(nextStatus);
        job.setLeaseOwner(null);
        job.setLeaseExpiresAt(null);
        job.setLastErrorCode(truncate(errorCode, 80));
        job.setLastErrorMessage(truncate(safeErrorMessage, 1000));
        if (canRetry) {
            job.setAvailableAt(nextAvailableAt != null ? nextAvailableAt : Instant.now().plusSeconds(30));
        }
        jobRepository.saveAndFlush(job);
        return true;
    }

    @Transactional
    public int cancelPendingJobsForMeeting(UUID meetingId) {
        List<ProcessingJob> jobs = jobRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);
        int cancelled = 0;
        for (ProcessingJob job : jobs) {
            if (job.getStatus().canTransitionTo(ProcessingJobStatus.CANCELLED)) {
                job.setStatus(ProcessingJobStatus.CANCELLED);
                job.setLeaseOwner(null);
                job.setLeaseExpiresAt(null);
                cancelled++;
            }
        }
        if (cancelled > 0) {
            jobRepository.saveAllAndFlush(jobs);
        }
        return cancelled;
    }

    @Transactional
    public ProcessingJob retryTerminalJob(UUID jobId) {
        ProcessingJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Processing job not found"));

        if (!job.getStatus().canTransitionTo(ProcessingJobStatus.PENDING)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Only failed jobs can be retried (current status: " + job.getStatus() + ")"
            );
        }

        job.setStatus(ProcessingJobStatus.PENDING);
        job.setAvailableAt(Instant.now());
        job.setLeaseOwner(null);
        job.setLeaseExpiresAt(null);
        job.setLastErrorCode(null);
        job.setLastErrorMessage(null);
        if (job.getAttemptCount() >= job.getMaxAttempts()) {
            job.setMaxAttempts(job.getAttemptCount() + 1);
        }
        return jobRepository.saveAndFlush(job);
    }

    private boolean isOwnedBy(ProcessingJob job, String leaseOwner, long expectedClaimVersion) {
        return job.getStatus() == ProcessingJobStatus.PROCESSING
                && job.getClaimVersion() == expectedClaimVersion
                && leaseOwner != null
                && leaseOwner.equals(job.getLeaseOwner());
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
