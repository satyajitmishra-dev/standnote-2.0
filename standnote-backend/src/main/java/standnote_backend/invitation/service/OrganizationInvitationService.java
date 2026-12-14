package standnote_backend.invitation.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.email.entity.EmailOutbox;
import standnote_backend.billing.service.QuotaEnforcementService;
import standnote_backend.email.enums.EmailType;
import standnote_backend.email.repository.EmailOutboxRepository;
import standnote_backend.email.service.EmailOutboxService;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.exception.ApiException;
import standnote_backend.invitation.config.InvitationProperties;
import standnote_backend.invitation.dto.CreateInvitationRequestDto;
import standnote_backend.invitation.dto.InvitationActionResponseDto;
import standnote_backend.invitation.dto.InvitationPreviewResponseDto;
import standnote_backend.invitation.dto.OrganizationInvitationResponseDto;
import standnote_backend.invitation.entity.OrganizationInvitation;
import standnote_backend.invitation.enums.InvitationStatus;
import standnote_backend.invitation.repository.OrganizationInvitationRepository;
import standnote_backend.repository.OrganizationMemberRepository;
import standnote_backend.repository.OrganizationRepository;
import standnote_backend.repository.UserRepository;
import standnote_backend.service.TenantSecurityService;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationInvitationService {

    private final OrganizationInvitationRepository invitationRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final TenantSecurityService tenantSecurityService;
    private final QuotaEnforcementService quotaEnforcementService;
    private final EmailOutboxService outboxService;
    private final EmailOutboxRepository outboxRepository;
    private final InvitationProperties invitationProperties;

    private final SecureRandom secureRandom = new SecureRandom();
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Transactional
    public OrganizationInvitationResponseDto createInvitation(
            UUID organizationId,
            UUID inviterUserId,
            CreateInvitationRequestDto request
    ) {
        OrganizationMember actor = tenantSecurityService.requireAdminOrOwner(organizationId, inviterUserId);
        validateRoleAuthority(actor.getRole(), request.getRole());
        quotaEnforcementService.enforceMemberCapacityAllowed(organizationId, true);

        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found"));
        User inviter = userRepository.findById(inviterUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        String normalizedEmail = request.getEmail().trim().toLowerCase();

        userRepository.findByEmail(normalizedEmail).ifPresent(existingUser -> {
            if (memberRepository.existsByOrganizationIdAndUserId(organizationId, existingUser.getId())) {
                throw new ApiException(HttpStatus.CONFLICT, "USER_ALREADY_MEMBER",
                        "This user is already a member of the organization.");
            }
        });

        if (invitationRepository.existsByOrganizationIdAndInvitedEmailAndStatus(
                organizationId, normalizedEmail, InvitationStatus.PENDING)) {
            throw new ApiException(HttpStatus.CONFLICT, "INVITATION_ALREADY_EXISTS",
                    "A pending invitation already exists for this email address.");
        }

        String rawToken = generateOpaqueToken();
        String tokenHash = sha256Hex(rawToken);
        Instant now = Instant.now();
        Instant expiresAt = now.plus(invitationProperties.getExpirationHours(), ChronoUnit.HOURS);

        OrganizationInvitation invitation = OrganizationInvitation.builder()
                .organization(org)
                .invitedBy(inviter)
                .invitedEmail(normalizedEmail)
                .invitedRole(request.getRole())
                .tokenHash(tokenHash)
                .status(InvitationStatus.PENDING)
                .resendCount(0)
                .lastSentAt(now)
                .expiresAt(expiresAt)
                .build();

        try {
            invitation = invitationRepository.saveAndFlush(invitation);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "INVITATION_ALREADY_EXISTS",
                    "A pending invitation already exists for this email address.");
        }

        EmailOutbox outbox = queueInvitationEmail(invitation, org.getName(), inviter.getFullName(), rawToken, "invite:" + invitation.getId() + ":0");
        return OrganizationInvitationResponseDto.from(invitation, outbox.getDeliveryStatus().name());
    }

    @Transactional(readOnly = true)
    public Page<OrganizationInvitationResponseDto> listInvitations(
            UUID organizationId,
            UUID currentUserId,
            InvitationStatus status,
            Pageable pageable
    ) {
        tenantSecurityService.requireAdminOrOwner(organizationId, currentUserId);
        Page<OrganizationInvitation> page = status != null
                ? invitationRepository.findByOrganizationIdAndStatusWithInviter(organizationId, status, pageable)
                : invitationRepository.findByOrganizationIdWithInviter(organizationId, pageable);

        return page.map(inv -> {
            String emailStatus = outboxRepository.findTopByRelatedResourceIdOrderByCreatedAtDesc(inv.getId())
                    .map(o -> o.getDeliveryStatus().name())
                    .orElse("UNKNOWN");
            return OrganizationInvitationResponseDto.from(inv, emailStatus);
        });
    }

    @Transactional
    public OrganizationInvitationResponseDto resendInvitation(
            UUID organizationId,
            UUID invitationId,
            UUID currentUserId
    ) {
        OrganizationMember actor = tenantSecurityService.requireAdminOrOwner(organizationId, currentUserId);
        OrganizationInvitation invitation = invitationRepository.findByIdAndOrganizationId(invitationId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVITATION_NOT_FOUND", "Invitation not found"));

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "INVITATION_NOT_PENDING",
                    "Only pending invitations can be resent.");
        }
        validateRoleAuthority(actor.getRole(), invitation.getInvitedRole());

        Instant now = Instant.now();
        if (invitation.getLastSentAt() != null) {
            long elapsed = ChronoUnit.SECONDS.between(invitation.getLastSentAt(), now);
            int cooldown = invitationProperties.getResendCooldownSeconds();
            if (elapsed < cooldown) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "VERIFICATION_RATE_LIMITED",
                        "Please wait " + (cooldown - elapsed) + " seconds before resending this invitation.");
            }
        }
        if (invitation.getResendCount() >= invitationProperties.getMaxResendsPerHour()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "VERIFICATION_RATE_LIMITED",
                    "Maximum resend limit reached for this invitation.");
        }

        outboxService.cancelPendingEmailsForResource(invitation.getId());

        String rawToken = generateOpaqueToken();
        invitation.setTokenHash(sha256Hex(rawToken));
        invitation.setExpiresAt(now.plus(invitationProperties.getExpirationHours(), ChronoUnit.HOURS));
        invitation.setLastSentAt(now);
        invitation.setResendCount(invitation.getResendCount() + 1);
        invitation = invitationRepository.saveAndFlush(invitation);

        EmailOutbox outbox = queueInvitationEmail(
                invitation,
                invitation.getOrganization().getName(),
                invitation.getInvitedBy().getFullName(),
                rawToken,
                "invite:" + invitation.getId() + ":" + invitation.getResendCount()
        );
        return OrganizationInvitationResponseDto.from(invitation, outbox.getDeliveryStatus().name());
    }

    @Transactional
    public OrganizationInvitationResponseDto revokeInvitation(
            UUID organizationId,
            UUID invitationId,
            UUID currentUserId
    ) {
        tenantSecurityService.requireAdminOrOwner(organizationId, currentUserId);
        OrganizationInvitation invitation = invitationRepository.findByIdAndOrganizationId(invitationId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVITATION_NOT_FOUND", "Invitation not found"));

        if (invitation.getStatus() == InvitationStatus.REVOKED) {
            return OrganizationInvitationResponseDto.from(invitation, "CANCELLED");
        }
        if (invitation.getStatus() == InvitationStatus.ACCEPTED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVITATION_ALREADY_ACCEPTED",
                    "Cannot revoke an invitation that has already been accepted.");
        }

        invitation.setStatus(InvitationStatus.REVOKED);
        invitation.setRevokedAt(Instant.now());
        invitation = invitationRepository.saveAndFlush(invitation);
        outboxService.cancelPendingEmailsForResource(invitation.getId());

        return OrganizationInvitationResponseDto.from(invitation, "CANCELLED");
    }

    @Transactional(readOnly = true)
    public InvitationPreviewResponseDto previewInvitation(String rawToken) {
        OrganizationInvitation inv = invitationRepository.findByTokenHashWithDetails(sha256Hex(rawToken.trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVITATION_NOT_FOUND",
                        "This invitation link is invalid."));

        boolean expired = inv.getExpiresAt().isBefore(Instant.now()) || inv.getStatus() == InvitationStatus.EXPIRED;
        return InvitationPreviewResponseDto.builder()
                .organizationName(inv.getOrganization().getName())
                .inviterName(inv.getInvitedBy().getFullName())
                .role(inv.getInvitedRole())
                .status(expired && inv.getStatus() == InvitationStatus.PENDING ? InvitationStatus.EXPIRED : inv.getStatus())
                .expiresAt(inv.getExpiresAt())
                .expired(expired)
                .build();
    }

    @Transactional
    public InvitationActionResponseDto acceptInvitation(String rawToken, UUID currentUserId) {
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (!user.isEmailVerified() || user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before accepting an invitation.");
        }
        OrganizationInvitation inv = invitationRepository.findByTokenHashWithDetailsForUpdate(sha256Hex(rawToken.trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVITATION_NOT_FOUND",
                        "This invitation link is invalid."));

        validateRecipientAndState(inv, user);

        Organization org = inv.getOrganization();
        quotaEnforcementService.enforceMemberCapacityAllowed(org.getId(), false);
        if (memberRepository.existsByOrganizationIdAndUserId(org.getId(), user.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "USER_ALREADY_MEMBER",
                    "You are already a member of this organization.");
        }

        OrganizationMember member = OrganizationMember.builder()
                .organization(org)
                .user(user)
                .role(inv.getInvitedRole())
                .build();
        try {
            memberRepository.saveAndFlush(member);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "USER_ALREADY_MEMBER",
                    "You are already a member of this organization.");
        }

        inv.setStatus(InvitationStatus.ACCEPTED);
        inv.setAcceptedBy(user);
        inv.setAcceptedAt(Instant.now());
        invitationRepository.saveAndFlush(inv);

        return InvitationActionResponseDto.builder()
                .organizationId(org.getId())
                .organizationName(org.getName())
                .role(inv.getInvitedRole())
                .status(InvitationStatus.ACCEPTED)
                .build();
    }

    @Transactional
    public InvitationActionResponseDto declineInvitation(String rawToken, UUID currentUserId) {
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (!user.isEmailVerified() || user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before responding to an invitation.");
        }

        OrganizationInvitation inv = invitationRepository.findByTokenHashWithDetailsForUpdate(sha256Hex(rawToken.trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVITATION_NOT_FOUND",
                        "This invitation link is invalid."));

        validateRecipientAndState(inv, user);

        inv.setStatus(InvitationStatus.DECLINED);
        inv.setDeclinedAt(Instant.now());
        invitationRepository.saveAndFlush(inv);

        return InvitationActionResponseDto.builder()
                .organizationId(inv.getOrganization().getId())
                .organizationName(inv.getOrganization().getName())
                .role(inv.getInvitedRole())
                .status(InvitationStatus.DECLINED)
                .build();
    }

    private void validateRecipientAndState(OrganizationInvitation inv, User user) {
        if (inv.getStatus() == InvitationStatus.REVOKED) {
            throw new ApiException(HttpStatus.GONE, "INVITATION_REVOKED",
                    "This invitation has been revoked by an administrator.");
        }
        if (inv.getStatus() == InvitationStatus.ACCEPTED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVITATION_ALREADY_ACCEPTED",
                    "This invitation has already been accepted.");
        }
        if (inv.getStatus() == InvitationStatus.DECLINED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVITATION_DECLINED",
                    "This invitation has already been declined.");
        }
        if (inv.getStatus() == InvitationStatus.EXPIRED || inv.getExpiresAt().isBefore(Instant.now())) {
            inv.setStatus(InvitationStatus.EXPIRED);
            invitationRepository.saveAndFlush(inv);
            throw new ApiException(HttpStatus.GONE, "INVITATION_EXPIRED",
                    "This invitation has expired.");
        }
        if (!user.getEmail().trim().equalsIgnoreCase(inv.getInvitedEmail())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INVITATION_EMAIL_MISMATCH",
                    "This invitation was sent to a different email address. Please sign in using the invited email address.");
        }
    }

    private void validateRoleAuthority(OrganizationRole actorRole, OrganizationRole targetRole) {
        if (targetRole == OrganizationRole.OWNER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INVITATION_ROLE_NOT_ALLOWED",
                    "Owner role cannot be assigned through invitations.");
        }
        if (actorRole == OrganizationRole.ADMIN && targetRole == OrganizationRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INVITATION_ROLE_NOT_ALLOWED",
                    "Admins can only invite Member or Viewer roles.");
        }
    }

    private EmailOutbox queueInvitationEmail(
            OrganizationInvitation inv,
            String orgName,
            String inviterName,
            String rawToken,
            String idempotencyKey
    ) {
        try {
            String payloadJson = objectMapper.writeValueAsString(Map.of(
                    "organizationName", orgName,
                    "inviterName", inviterName,
                    "role", inv.getInvitedRole().name(),
                    "rawToken", rawToken,
                    "expirationHours", invitationProperties.getExpirationHours()
            ));
            return outboxService.enqueueEmail(
                    EmailType.ORGANIZATION_INVITATION,
                    inv.getInvitedEmail(),
                    "ORGANIZATION_INVITATION",
                    inv.getId(),
                    payloadJson,
                    idempotencyKey
            );
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to enqueue invitation email", ex);
        }
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
