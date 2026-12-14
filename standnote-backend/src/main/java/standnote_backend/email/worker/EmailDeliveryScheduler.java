package standnote_backend.email.worker;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import standnote_backend.email.entity.EmailOutbox;
import standnote_backend.email.service.EmailOutboxService;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "email", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class EmailDeliveryScheduler {

    private final EmailOutboxService outboxService;
    private final EmailDeliveryWorker worker;

    @Qualifier("emailTaskExecutor")
    private final ThreadPoolTaskExecutor emailTaskExecutor;

    @Qualifier("emailWorkerId")
    private final String emailWorkerId;

    @EventListener(ApplicationReadyEvent.class)
    public void recoverOnStartup() {
        outboxService.recoverAbandonedEmails(20);
    }

    @Scheduled(fixedDelayString = "${email.delivery.recovery-interval:30000}")
    public void recoverAbandoned() {
        outboxService.recoverAbandonedEmails(20);
    }

    @Scheduled(fixedDelayString = "${email.delivery.poll-interval:2000}")
    public void pollAndDeliver() {
        int available = emailTaskExecutor.getMaxPoolSize()
                - emailTaskExecutor.getActiveCount()
                - emailTaskExecutor.getThreadPoolExecutor().getQueue().size();
        if (available <= 0) {
            return;
        }

        List<EmailOutbox> claimed = outboxService.claimClaimableEmails(available, emailWorkerId);
        for (EmailOutbox item : claimed) {
            emailTaskExecutor.execute(() -> worker.deliver(item, emailWorkerId));
        }
    }
}
