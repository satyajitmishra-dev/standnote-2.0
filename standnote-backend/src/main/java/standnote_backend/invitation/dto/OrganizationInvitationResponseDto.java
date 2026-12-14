package standnote_backend.invitation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.invitation.entity.OrganizationInvitation;
import standnote_backend.invitation.enums.InvitationStatus;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationInvitationResponseDto {

    private UUID id;
    private UUID organizationId;
    private String email;
    private OrganizationRole role;
    private InvitationStatus status;
    private String emailStatus;
    private String invitedByName;
    private Instant expiresAt;
    private Instant lastSentAt;
    private Instant createdAt;

    public static OrganizationInvitationResponseDto from(OrganizationInvitation inv, String emailStatus) {
        return OrganizationInvitationResponseDto.builder()
                .id(inv.getId())
                .organizationId(inv.getOrganization() != null ? inv.getOrganization().getId() : null)
                .email(inv.getInvitedEmail())
                .role(inv.getInvitedRole())
                .status(inv.getStatus())
                .emailStatus(emailStatus)
                .invitedByName(inv.getInvitedBy() != null ? inv.getInvitedBy().getFullName() : null)
                .expiresAt(inv.getExpiresAt())
                .lastSentAt(inv.getLastSentAt())
                .createdAt(inv.getCreatedAt())
                .build();
    }
}
