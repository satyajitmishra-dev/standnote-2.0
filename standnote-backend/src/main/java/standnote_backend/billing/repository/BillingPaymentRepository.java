package standnote_backend.billing.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import standnote_backend.billing.entity.BillingPayment;

import java.util.Optional;
import java.util.UUID;

public interface BillingPaymentRepository extends JpaRepository<BillingPayment, UUID> {

    Optional<BillingPayment> findByProviderPaymentId(String providerPaymentId);

    Page<BillingPayment> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
}
