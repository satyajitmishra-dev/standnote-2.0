package standnote_backend.dtos.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.entity.organization.OrganizationMember;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserOrganizationResponseDto {

    private UUID organizationId;
    private String name;
    private String slug;
    private String role;
    private OffsetDateTime joinedAt;

    public static UserOrganizationResponseDto from(OrganizationMember member) {
        if (member == null || member.getOrganization() == null) {
            return null;
        }
        return UserOrganizationResponseDto.builder()
                .organizationId(member.getOrganization().getId())
                .name(member.getOrganization().getName())
                .slug(member.getOrganization().getSlug())
                .role(member.getRole() != null ? member.getRole().name() : null)
                .joinedAt(member.getCreatedAt())
                .build();
    }
}

