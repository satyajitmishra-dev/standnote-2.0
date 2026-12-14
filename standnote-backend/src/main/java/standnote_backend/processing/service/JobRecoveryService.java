package standnote_backend.processing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.processing.enums.ProcessingJobStatus;
import standnote_backend.processing.repository.ProcessingJobRepository;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobRecoveryService {

    private final ProcessingJobRepository jobRepository;
    private final RetryPolicyService retryPolicyService;

    /**
     * Recovers jobs whose lease expired (e.g. after a JVM crash or restart).
     * Increments claimVersion so any surviving stale worker cannot overwrite results.
     */
    @Transactional
    public int recoverAbandonedJobs(int batchSize) {
        Instant now = Instant.now();
        List<ProcessingJob> expired = jobRepository.findAndLockExpiredLeaseJobs(now, batchSize);
        if (expired.isEmpty()) {
            return 0;
        }

        int recoveredCount = 0;
        for (ProcessingJob job : expired) {
            boolean canRetry = job.getAttemptCount() < job.getMaxAttempts();
            ProcessingJobStatus nextStatus = canRetry
                    ? ProcessingJobStatus.RETRY_SCHEDULED
                    : ProcessingJobStatus.FAILED;

            if (!job.getStatus().canTransitionTo(nextStatus)) {
                continue;
            }

            job.setStatus(nextStatus);
            job.setClaimVersion(job.getClaimVersion() + 1L);
            job.setLeaseOwner(null);
            job.setLeaseExpiresAt(null);
            job.setLastErrorCode(canRetry ? "LEASE_EXPIRED" : "LEASE_EXPIRED_MAX_ATTEMPTS");
            job.setLastErrorMessage(canRetry
                    ? "Worker lease expired before completion; scheduled for recovery retry."
                    : "Processing exceeded maximum recovery attempts.");

            if (canRetry) {
                job.setAvailableAt(now.plus(retryPolicyService.computeBackoffWithJitter(job.getAttemptCount())));
            }
            recoveredCount++;
        }

        if (recoveredCount > 0) {
            jobRepository.saveAllAndFlush(expired);
            log.warn("Recovered {} abandoned processing job(s) with expired leases", recoveredCount);
        }
        return recoveredCount;
    }
}
