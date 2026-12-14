package standnote_backend.invitation.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.invitation.entity.OrganizationInvitation;
import standnote_backend.invitation.enums.InvitationStatus;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrganizationInvitationRepository extends JpaRepository<OrganizationInvitation, UUID> {

    @Query("SELECT i FROM OrganizationInvitation i JOIN FETCH i.organization JOIN FETCH i.invitedBy WHERE i.tokenHash = :tokenHash")
    Optional<OrganizationInvitation> findByTokenHashWithDetails(@Param("tokenHash") String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM OrganizationInvitation i JOIN FETCH i.organization JOIN FETCH i.invitedBy WHERE i.tokenHash = :tokenHash")
    Optional<OrganizationInvitation> findByTokenHashWithDetailsForUpdate(@Param("tokenHash") String tokenHash);

    Optional<OrganizationInvitation> findByIdAndOrganizationId(UUID id, UUID organizationId);

    long countByOrganizationIdAndStatus(UUID organizationId, InvitationStatus status);

    boolean existsByOrganizationIdAndInvitedEmailAndStatus(
            UUID organizationId,
            String invitedEmail,
            InvitationStatus status
    );

    @Query(
        value = "SELECT i FROM OrganizationInvitation i JOIN FETCH i.invitedBy WHERE i.organization.id = :orgId",
        countQuery = "SELECT COUNT(i) FROM OrganizationInvitation i WHERE i.organization.id = :orgId"
    )
    Page<OrganizationInvitation> findByOrganizationIdWithInviter(@Param("orgId") UUID orgId, Pageable pageable);

    @Query(
        value = "SELECT i FROM OrganizationInvitation i JOIN FETCH i.invitedBy WHERE i.organization.id = :orgId AND i.status = :status",
        countQuery = "SELECT COUNT(i) FROM OrganizationInvitation i WHERE i.organization.id = :orgId AND i.status = :status"
    )
    Page<OrganizationInvitation> findByOrganizationIdAndStatusWithInviter(
            @Param("orgId") UUID orgId,
            @Param("status") InvitationStatus status,
            Pageable pageable
    );
}
