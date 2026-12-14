package standnote_backend.dtos.organization;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.entity.organization.OrganizationRole;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMemberRoleRequestDto {

    @NotNull(message = "Role is required")
    private OrganizationRole role;
}

