package standnote_backend.billing.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import standnote_backend.billing.entity.SubscriptionUsage;

import java.util.Optional;
import java.util.UUID;

public interface SubscriptionUsageRepository extends JpaRepository<SubscriptionUsage, UUID> {

    Optional<SubscriptionUsage> findByUserId(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM SubscriptionUsage u WHERE u.user.id = :userId")
    Optional<SubscriptionUsage> findByUserIdForUpdate(@Param("userId") UUID userId);
}
