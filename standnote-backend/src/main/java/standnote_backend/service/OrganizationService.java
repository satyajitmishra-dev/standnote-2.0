package standnote_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.service.QuotaEnforcementService;
import standnote_backend.dtos.organization.CreateOrganizationRequestDto;
import standnote_backend.dtos.organization.OrganizationDetailsResponseDto;
import standnote_backend.dtos.organization.OrganizationResponseDto;
import standnote_backend.dtos.organization.UpdateOrganizationRequestDto;
import standnote_backend.dtos.organization.UserOrganizationResponseDto;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.OrganizationMemberRepository;
import standnote_backend.repository.OrganizationRepository;
import standnote_backend.repository.UserRepository;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final UserRepository userRepository;
    private final TenantSecurityService tenantSecurityService;
    private final QuotaEnforcementService quotaEnforcementService;

    /**
     * Creates a new organization and assigns the authenticated user as OWNER.
     * Generates a unique slug automatically if none is provided.
     */
    @Transactional
    public OrganizationResponseDto createOrganization(CreateOrganizationRequestDto request, UUID userId) {
        quotaEnforcementService.enforceWorkspaceCreationAllowed(userId);
        String normalizedSlug;
        if (request.getSlug() == null || request.getSlug().trim().isEmpty()) {
            normalizedSlug = generateUniqueSlug(request.getName().trim());
        } else {
            normalizedSlug = request.getSlug().trim().toLowerCase();
        }

        if (organizationRepository.existsBySlug(normalizedSlug)) {
            throw new ApiException(HttpStatus.CONFLICT, "An organization with this slug already exists");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        Organization organization = Organization.builder()
                .name(request.getName().trim())
                .slug(normalizedSlug)
                .billingUser(user)
                .build();

        Organization savedOrg = organizationRepository.save(organization);

        OrganizationMember ownerMember = OrganizationMember.builder()
                .organization(savedOrg)
                .user(user)
                .role(OrganizationRole.OWNER)
                .build();

        organizationMemberRepository.save(ownerMember);

        log.info("Created organization: {} ({}) with owner: {}", savedOrg.getName(), savedOrg.getId(), userId);
        return OrganizationResponseDto.from(savedOrg);
    }

    private String generateUniqueSlug(String name) {
        String base = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (base.isEmpty()) {
            base = "workspace";
        }
        if (base.length() > 80) {
            base = base.substring(0, 80);
        }
        String slug = base;
        int counter = 1;
        while (organizationRepository.existsBySlug(slug)) {
            slug = base + "-" + counter++;
        }
        return slug;
    }

    /**
     * Retrieves paginated list of organizations for which the authenticated user is an active member.
     */
    @Transactional(readOnly = true)
    public Page<UserOrganizationResponseDto> listMyOrganizations(UUID userId, Pageable pageable) {
        return organizationMemberRepository.findAllByUserIdWithOrganization(userId, pageable)
                .map(UserOrganizationResponseDto::from);
    }

    /**
     * Retrieves organization details after verifying membership.
     */
    @Transactional(readOnly = true)
    public OrganizationDetailsResponseDto getOrganizationDetails(UUID organizationId, UUID userId) {
        OrganizationMember member = tenantSecurityService.requireMembership(organizationId, userId);
        Organization organization = member.getOrganization();

        long memberCount = organizationMemberRepository.countByOrganizationId(organizationId);

        return OrganizationDetailsResponseDto.from(organization, member.getRole().name(), memberCount);
    }

    /**
     * Updates organization name and/or slug. Permitted only for OWNER and ADMIN.
     */
    @Transactional
    public OrganizationResponseDto updateOrganization(UUID organizationId, UpdateOrganizationRequestDto request, UUID userId) {
        tenantSecurityService.requireAdminOrOwner(organizationId, userId);

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found"));

        if (request.getName() != null && !request.getName().isBlank()) {
            organization.setName(request.getName().trim());
        }

        if (request.getSlug() != null && !request.getSlug().isBlank()) {
            String normalizedSlug = request.getSlug().trim().toLowerCase();
            if (organizationRepository.existsBySlugAndIdNot(normalizedSlug, organizationId)) {
                throw new ApiException(HttpStatus.CONFLICT, "An organization with this slug already exists");
            }
            organization.setSlug(normalizedSlug);
        }

        Organization updatedOrg = organizationRepository.save(organization);
        log.info("Updated organization: {} by user: {}", organizationId, userId);
        return OrganizationResponseDto.from(updatedOrg);
    }

    /**
     * Deletes an organization and cascades deletion to memberships. Permitted only for OWNER.
     */
    @Transactional
    public void deleteOrganization(UUID organizationId, UUID userId) {
        tenantSecurityService.requireOwner(organizationId, userId);

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found"));

        organizationRepository.delete(organization);
        log.warn("Organization deleted: {} ({}) by owner: {}", organization.getName(), organizationId, userId);
    }
}

