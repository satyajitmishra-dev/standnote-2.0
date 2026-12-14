package standnote_backend.billing.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.enums.SubscriptionPlanCode;

import java.util.List;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, SubscriptionPlanCode> {
    List<SubscriptionPlan> findByActiveTrueOrderByPriceMonthlyPaiseAsc();
}
