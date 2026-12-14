package standnote_backend.processing.worker;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import standnote_backend.processing.config.ProcessingProperties;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.processing.service.MeetingProcessingService;
import standnote_backend.processing.service.ProcessingJobService;
import standnote_backend.processing.service.RetryPolicyService;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessingJobWorker {

    private final ProcessingJobService jobService;
    private final ProcessingJobExecutionService executionService;
    private final MeetingProcessingService meetingProcessingService;
    private final RetryPolicyService retryPolicyService;
    private final ProcessingProperties properties;

    private final ScheduledExecutorService leaseHeartbeatExecutor =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "processing-lease-heartbeat");
                t.setDaemon(true);
                return t;
            });

    public void execute(ProcessingJob job, String leaseOwner) {
        long claimVersion = job.getClaimVersion();
        log.info("Worker {} executing jobId={}, type={}, attempt={}/{}",
                leaseOwner, job.getId(), job.getJobType(), job.getAttemptCount(), job.getMaxAttempts());

        long renewIntervalMs = Math.max(10_000L, properties.getLeaseDuration().toMillis() / 3L);
        ScheduledFuture<?> heartbeat = leaseHeartbeatExecutor.scheduleAtFixedRate(
                () -> {
                    try {
                        jobService.renewLease(job.getId(), leaseOwner, claimVersion);
                    } catch (Exception ex) {
                        log.debug("Lease renewal failed for jobId={}: {}", job.getId(), ex.getMessage());
                    }
                },
                renewIntervalMs,
                renewIntervalMs,
                TimeUnit.MILLISECONDS
        );

        try {
            executionService.executeStage(job);
            boolean completed = jobService.markCompleted(job.getId(), leaseOwner, claimVersion);
            if (completed) {
                log.info("Worker {} completed jobId={}, type={}",
                        leaseOwner, job.getId(), job.getJobType());
                meetingProcessingService.onJobCompleted(job);
            }
        } catch (Exception ex) {
            RetryPolicyService.FailureDecision decision =
                    retryPolicyService.evaluate(ex, job.getAttemptCount(), job.getMaxAttempts());

            log.warn("Worker {} failed jobId={}, type={}, retryable={}, code={}: {}",
                    leaseOwner, job.getId(), job.getJobType(), decision.retryable(),
                    decision.errorCode(), ex.getMessage());

            boolean updated = jobService.markFailure(
                    job.getId(),
                    leaseOwner,
                    claimVersion,
                    decision.errorCode(),
                    decision.safeMessage(),
                    decision.retryable(),
                    decision.nextAvailableAt()
            );
            if (updated && (!decision.retryable() || job.getAttemptCount() >= job.getMaxAttempts())) {
                meetingProcessingService.onJobTerminallyFailed(job);
            }
        } finally {
            heartbeat.cancel(false);
        }
    }

    @PreDestroy
    public void shutdown() {
        leaseHeartbeatExecutor.shutdownNow();
    }
}
