package standnote_backend.invitation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.invitation.enums.InvitationStatus;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvitationPreviewResponseDto {
    private String organizationName;
    private String inviterName;
    private OrganizationRole role;
    private InvitationStatus status;
    private Instant expiresAt;
    private boolean expired;
}
