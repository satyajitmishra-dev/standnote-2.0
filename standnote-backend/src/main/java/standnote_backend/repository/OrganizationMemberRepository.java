package standnote_backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, UUID> {

    Optional<OrganizationMember> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    boolean existsByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    @Query("SELECT om FROM OrganizationMember om JOIN FETCH om.organization WHERE om.user.id = :userId")
    Page<OrganizationMember> findAllByUserIdWithOrganization(@Param("userId") UUID userId, Pageable pageable);

    @Query(value = "SELECT om FROM OrganizationMember om JOIN FETCH om.user WHERE om.organization.id = :organizationId",
           countQuery = "SELECT COUNT(om) FROM OrganizationMember om WHERE om.organization.id = :organizationId")
    Page<OrganizationMember> findAllByOrganizationIdWithUser(@Param("organizationId") UUID organizationId, Pageable pageable);

    long countByOrganizationIdAndRole(UUID organizationId, OrganizationRole role);

    long countByOrganizationId(UUID organizationId);

    long countByUserIdAndRole(UUID userId, OrganizationRole role);

    Optional<OrganizationMember> findFirstByOrganizationIdAndRoleOrderByCreatedAtAsc(
            UUID organizationId, OrganizationRole role);
}

