package standnote_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.dtos.organization.OrganizationMemberResponseDto;
import standnote_backend.dtos.organization.UpdateMemberRoleRequestDto;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.OrganizationMemberRepository;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationMemberService {

    private final OrganizationMemberRepository organizationMemberRepository;
    private final TenantSecurityService tenantSecurityService;

    /**
     * Lists members of an organization with pagination. Accessible by any active member.
     */
    @Transactional(readOnly = true)
    public Page<OrganizationMemberResponseDto> listMembers(UUID organizationId, UUID currentUserId, Pageable pageable) {
        tenantSecurityService.requireMembership(organizationId, currentUserId);
        return organizationMemberRepository.findAllByOrganizationIdWithUser(organizationId, pageable)
                .map(OrganizationMemberResponseDto::from);
    }

    /**
     * Updates a member's role with privilege escalation prevention and last-owner protection.
     */
    @Transactional
    public OrganizationMemberResponseDto updateMemberRole(UUID organizationId,
                                                          UUID memberId,
                                                          UpdateMemberRoleRequestDto request,
                                                          UUID currentUserId) {
        OrganizationMember actor = tenantSecurityService.requireAdminOrOwner(organizationId, currentUserId);

        OrganizationMember target = organizationMemberRepository.findById(memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization member not found"));

        if (!target.getOrganization().getId().equals(organizationId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Member does not belong to the specified organization");
        }

        // Prevent users from changing their own role
        if (target.getUser().getId().equals(currentUserId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot modify your own role");
        }

        OrganizationRole newRole = request.getRole();

        if (actor.getRole() == OrganizationRole.ADMIN) {
            // Admins cannot modify owners or other admins, and cannot promote to owner or admin
            if (target.getRole() == OrganizationRole.OWNER || target.getRole() == OrganizationRole.ADMIN) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Admins cannot modify the role of an Owner or another Admin");
            }
            if (newRole == OrganizationRole.OWNER || newRole == OrganizationRole.ADMIN) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Admins can only assign Member or Viewer roles");
            }
        }

        // If demoting an existing OWNER, ensure at least one other OWNER exists
        if (target.getRole() == OrganizationRole.OWNER && newRole != OrganizationRole.OWNER) {
            tenantSecurityService.ensureNotLastOwner(organizationId, memberId);
        }

        target.setRole(newRole);
        OrganizationMember updatedMember = organizationMemberRepository.save(target);
        log.info("Updated role of member: {} in org: {} to {} by user: {}", memberId, organizationId, newRole, currentUserId);
        return OrganizationMemberResponseDto.from(updatedMember);
    }

    /**
     * Removes a member from an organization.
     */
    @Transactional
    public void removeMember(UUID organizationId, UUID memberId, UUID currentUserId) {
        OrganizationMember actor = tenantSecurityService.requireAdminOrOwner(organizationId, currentUserId);

        OrganizationMember target = organizationMemberRepository.findById(memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization member not found"));

        if (!target.getOrganization().getId().equals(organizationId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Member does not belong to the specified organization");
        }

        if (target.getUser().getId().equals(currentUserId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use the leave endpoint to leave an organization");
        }

        if (actor.getRole() == OrganizationRole.ADMIN) {
            if (target.getRole() == OrganizationRole.OWNER || target.getRole() == OrganizationRole.ADMIN) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Admins cannot remove Owners or other Admins");
            }
        }

        if (target.getRole() == OrganizationRole.OWNER) {
            tenantSecurityService.ensureNotLastOwner(organizationId, memberId);
        }

        organizationMemberRepository.delete(target);
        log.info("Removed member: {} from org: {} by user: {}", memberId, organizationId, currentUserId);
    }

    /**
     * Allows the authenticated user to leave an organization, preserving last-owner integrity.
     */
    @Transactional
    public void leaveOrganization(UUID organizationId, UUID currentUserId) {
        OrganizationMember member = tenantSecurityService.requireMembership(organizationId, currentUserId);

        if (member.getRole() == OrganizationRole.OWNER) {
            tenantSecurityService.ensureNotLastOwner(organizationId, member.getId());
        }

        organizationMemberRepository.delete(member);
        log.info("User: {} left organization: {}", currentUserId, organizationId);
    }
}

