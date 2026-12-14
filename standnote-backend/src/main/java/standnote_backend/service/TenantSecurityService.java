package standnote_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.OrganizationMemberRepository;
import standnote_backend.repository.OrganizationRepository;

import java.util.Arrays;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantSecurityService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository organizationMemberRepository;

    /**
     * Verifies that the organization exists and that the user is an active member.
     * Prevents IDOR by returning 404 if org does not exist, or 403 if user is not a member.
     */
    @Transactional(readOnly = true)
    public OrganizationMember requireMembership(UUID organizationId, UUID userId) {
        if (!organizationRepository.existsById(organizationId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Organization not found");
        }

        return organizationMemberRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Access denied: you are not a member of this organization"));
    }

    /**
     * Verifies that the user has at least one of the specified roles within the organization.
     */
    @Transactional(readOnly = true)
    public OrganizationMember requireRole(UUID organizationId, UUID userId, OrganizationRole... allowedRoles) {
        OrganizationMember member = requireMembership(organizationId, userId);

        boolean hasRole = Arrays.asList(allowedRoles).contains(member.getRole());
        if (!hasRole) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to perform this operation");
        }

        return member;
    }

    /**
     * Helper to verify OWNER role.
     */
    @Transactional(readOnly = true)
    public OrganizationMember requireOwner(UUID organizationId, UUID userId) {
        return requireRole(organizationId, userId, OrganizationRole.OWNER);
    }

    /**
     * Helper to verify OWNER or ADMIN role.
     */
    @Transactional(readOnly = true)
    public OrganizationMember requireAdminOrOwner(UUID organizationId, UUID userId) {
        return requireRole(organizationId, userId, OrganizationRole.OWNER, OrganizationRole.ADMIN);
    }

    /**
     * Ensures an operation does not remove or demote the last remaining OWNER of the organization.
     * Acquires a pessimistic write lock on the organization row to serialize concurrent owner changes.
     */
    @Transactional
    public void ensureNotLastOwner(UUID organizationId, UUID targetMemberId) {
        organizationRepository.findByIdForUpdate(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found"));

        OrganizationMember targetMember = organizationMemberRepository.findById(targetMemberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization member not found"));

        if (!targetMember.getOrganization().getId().equals(organizationId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Member does not belong to the specified organization");
        }

        if (targetMember.getRole() == OrganizationRole.OWNER) {
            long ownerCount = organizationMemberRepository.countByOrganizationIdAndRole(organizationId, OrganizationRole.OWNER);
            if (ownerCount <= 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Operation rejected: an organization must have at least one active owner");
            }
        }
    }
}

