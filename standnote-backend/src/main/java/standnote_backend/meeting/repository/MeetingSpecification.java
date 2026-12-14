package standnote_backend.meeting.repository;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MeetingSpecification {

    public static Specification<Meeting> withFilters(
            UUID organizationId,
            MeetingStatus status,
            MeetingPlatform platform,
            Instant startDate,
            Instant endDate) {

        return (root, query, cb) -> {
            // Eager fetch createdBy for entity queries, but skip for count queries
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("createdBy", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            // Multi-tenant boundary: strictly enforce organizationId
            predicates.add(cb.equal(root.get("organization").get("id"), organizationId));

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (platform != null) {
                predicates.add(cb.equal(root.get("platform"), platform));
            }

            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("scheduledAt"), startDate));
            }

            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("scheduledAt"), endDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}

