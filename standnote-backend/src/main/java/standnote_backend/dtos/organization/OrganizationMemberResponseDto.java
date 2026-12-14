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
public class OrganizationMemberResponseDto {

    private UUID memberId;
    private UUID userId;
    private String fullName;
    private String email;
    private String role;
    private OffsetDateTime joinedAt;

    public static OrganizationMemberResponseDto from(OrganizationMember member) {
        if (member == null) {
            return null;
        }
        return OrganizationMemberResponseDto.builder()
                .memberId(member.getId())
                .userId(member.getUser() != null ? member.getUser().getId() : null)
                .fullName(member.getUser() != null ? member.getUser().getFullName() : null)
                .email(member.getUser() != null ? member.getUser().getEmail() : null)
                .role(member.getRole() != null ? member.getRole().name() : null)
                .joinedAt(member.getCreatedAt())
                .build();
    }
}

