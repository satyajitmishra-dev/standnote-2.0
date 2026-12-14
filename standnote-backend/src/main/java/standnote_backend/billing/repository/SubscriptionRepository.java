package standnote_backend.billing.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.enums.SubscriptionStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    @Query("""
            SELECT s FROM Subscription s
            WHERE s.user.id = :userId
              AND s.status IN ('FREE', 'ACTIVE', 'PAST_DUE', 'CANCEL_AT_PERIOD_END')
            """)
    Optional<Subscription> findCurrentByUserId(@Param("userId") UUID userId);

    Optional<Subscription> findByProviderSubscriptionId(String providerSubscriptionId);

    List<Subscription> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<Subscription> findByStatusInAndCurrentPeriodEndBefore(
            Collection<SubscriptionStatus> statuses, Instant cutoff);
}
