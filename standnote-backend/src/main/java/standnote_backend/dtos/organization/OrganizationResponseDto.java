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
public class OrganizationResponseDto {

    private UUID id;
    private String name;
    private String slug;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static OrganizationResponseDto from(Organization organization) {
        if (organization == null) {
            return null;
        }
        return OrganizationResponseDto.builder()
                .id(organization.getId())
                .name(organization.getName())
                .slug(organization.getSlug())
                .createdAt(organization.getCreatedAt())
                .updatedAt(organization.getUpdatedAt())
                .build();
    }
}

