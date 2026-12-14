package standnote_backend.dashboard.repository;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MeetingSearchSpecification {

    public static Specification<Meeting> withSearchFilters(
            UUID organizationId,
            String queryKeyword,
            MeetingStatus status,
            MeetingPlatform platform,
            Instant startDate,
            Instant endDate) {

        return (root, query, cb) -> {
            // Eager fetch createdBy for non-count query
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("createdBy", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            // Multi-tenant boundary
            predicates.add(cb.equal(root.get("organization").get("id"), organizationId));

            // Keyword search by title (case-insensitive substring)
            if (StringUtils.hasText(queryKeyword)) {
                String pattern = "%" + queryKeyword.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("title")), pattern));
            }

            // Status filter
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            // Platform filter
            if (platform != null) {
                predicates.add(cb.equal(root.get("platform"), platform));
            }

            // Date range filter (against scheduledAt or createdAt fallback)
            if (startDate != null) {
                predicates.add(cb.or(
                        cb.and(cb.isNotNull(root.get("scheduledAt")), cb.greaterThanOrEqualTo(root.get("scheduledAt"), startDate)),
                        cb.and(cb.isNull(root.get("scheduledAt")), cb.greaterThanOrEqualTo(root.get("createdAt"), startDate))
                ));
            }

            if (endDate != null) {
                predicates.add(cb.or(
                        cb.and(cb.isNotNull(root.get("scheduledAt")), cb.lessThanOrEqualTo(root.get("scheduledAt"), endDate)),
                        cb.and(cb.isNull(root.get("scheduledAt")), cb.lessThanOrEqualTo(root.get("createdAt"), endDate))
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
