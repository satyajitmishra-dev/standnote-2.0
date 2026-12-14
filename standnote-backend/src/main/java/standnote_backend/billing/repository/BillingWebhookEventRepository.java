package standnote_backend.billing.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import standnote_backend.billing.entity.BillingWebhookEvent;

import java.util.Optional;
import java.util.UUID;

public interface BillingWebhookEventRepository extends JpaRepository<BillingWebhookEvent, UUID> {
    Optional<BillingWebhookEvent> findByEventId(String eventId);
}
