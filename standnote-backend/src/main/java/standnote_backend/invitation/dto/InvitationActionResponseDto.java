package standnote_backend.invitation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.invitation.enums.InvitationStatus;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvitationActionResponseDto {
    private UUID organizationId;
    private String organizationName;
    private OrganizationRole role;
    private InvitationStatus status;
}
