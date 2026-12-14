package standnote_backend.processing.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import standnote_backend.processing.config.ProcessingProperties;
import standnote_backend.processing.entity.ProcessingJob;
import standnote_backend.processing.event.ProcessingDispatchRequestedEvent;
import standnote_backend.processing.service.JobRecoveryService;
import standnote_backend.processing.service.ProcessingJobService;
import standnote_backend.processing.worker.ProcessingJobWorker;

import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "processing", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class ProcessingJobScheduler {

    private final ProcessingProperties properties;
    private final ProcessingJobService jobService;
    private final JobRecoveryService jobRecoveryService;
    private final ProcessingJobWorker jobWorker;

    @Qualifier("processingTaskExecutor")
    private final ThreadPoolTaskExecutor processingTaskExecutor;

    @Qualifier("processingWorkerId")
    private final String processingWorkerId;

    @EventListener(ApplicationReadyEvent.class)
    public void recoverOnStartup() {
        jobRecoveryService.recoverAbandonedJobs(20);
    }

    @Scheduled(fixedDelayString = "${processing.scheduler.recovery-interval:30000}")
    public void recoverExpiredLeases() {
        jobRecoveryService.recoverAbandonedJobs(20);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onDispatchRequested(ProcessingDispatchRequestedEvent event) {
        try {
            processingTaskExecutor.execute(this::pollAndDispatch);
        } catch (TaskRejectedException ex) {
            log.debug("Executor busy on immediate wakeup ({}); scheduled poll will claim job", event.reason());
        }
    }

    @Scheduled(fixedDelayString = "${processing.scheduler.poll-interval:2000}")
    public void pollAndDispatch() {
        int maxConcurrency = Math.max(1, properties.getWorkerConcurrency());
        int activeCount = processingTaskExecutor.getActiveCount();
        int queuedCount = processingTaskExecutor.getThreadPoolExecutor().getQueue().size();
        int availableCapacity = maxConcurrency - activeCount - queuedCount;

        if (availableCapacity <= 0) {
            return;
        }

        List<ProcessingJob> claimed = jobService.claimAvailableJobs(availableCapacity, processingWorkerId);
        for (ProcessingJob job : claimed) {
            processingTaskExecutor.execute(() -> jobWorker.execute(job, processingWorkerId));
        }
    }
}
