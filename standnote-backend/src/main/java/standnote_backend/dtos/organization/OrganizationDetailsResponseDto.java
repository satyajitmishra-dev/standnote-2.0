package standnote_backend.dtos.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.entity.organization.Organization;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationDetailsResponseDto {

    private UUID id;
    private String name;
    private String slug;
    private String currentUserRole;
    private long memberCount;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static OrganizationDetailsResponseDto from(Organization organization, String currentUserRole, long memberCount) {
        if (organization == null) {
            return null;
        }
        return OrganizationDetailsResponseDto.builder()
                .id(organization.getId())
                .name(organization.getName())
                .slug(organization.getSlug())
                .currentUserRole(currentUserRole)
                .memberCount(memberCount)
                .createdAt(organization.getCreatedAt())
                .updatedAt(organization.getUpdatedAt())
                .build();
    }
}

