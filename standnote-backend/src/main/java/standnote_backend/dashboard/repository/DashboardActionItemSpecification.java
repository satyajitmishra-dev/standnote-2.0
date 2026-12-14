package standnote_backend.dashboard.repository;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import standnote_backend.actionitem.entity.ActionItem;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DashboardActionItemSpecification {

    public static Specification<ActionItem> withFilters(
            UUID organizationId,
            ActionItemStatus status,
            ActionPriority priority,
            UUID assigneeUserId,
            LocalDate dueDate,
            Boolean overdueOnly) {

        return (root, query, cb) -> {
            // Eager fetch meeting and assigneeUser for content queries to prevent N+1
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("meeting", JoinType.INNER);
                root.fetch("assigneeUser", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            // Multi-tenant boundary: strictly enforce organization_id
            predicates.add(cb.equal(root.get("organization").get("id"), organizationId));

            // Status filter
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else if (Boolean.TRUE.equals(overdueOnly)) {
                predicates.add(cb.notEqual(root.get("status"), ActionItemStatus.COMPLETED));
            } else {
                // By default in dashboard action items, show pending (non-completed) tasks
                predicates.add(cb.notEqual(root.get("status"), ActionItemStatus.COMPLETED));
            }

            // Priority filter
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }

            // Assignee filter
            if (assigneeUserId != null) {
                predicates.add(cb.equal(root.get("assigneeUser").get("id"), assigneeUserId));
            }

            // Due date filter
            if (dueDate != null) {
                predicates.add(cb.equal(root.get("dueDate"), dueDate));
            }

            // Overdue filter
            if (Boolean.TRUE.equals(overdueOnly)) {
                predicates.add(cb.isNotNull(root.get("dueDate")));
                predicates.add(cb.lessThan(root.get("dueDate"), LocalDate.now()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
