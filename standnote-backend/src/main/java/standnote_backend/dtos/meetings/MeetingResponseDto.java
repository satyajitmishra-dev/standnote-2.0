package standnote_backend.dtos.meetings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingResponseDto {
    private UUID id;
    private UUID organizationId;
    private String title;
    private String description;
    private String meetingUrl;
    private MeetingPlatform platform;
    private MeetingStatus status;
    private Instant scheduledAt;
    private Instant startedAt;
    private Instant endedAt;
    private MeetingCreatorDto createdBy;
    private Instant createdAt;
    private Instant updatedAt;

    public static MeetingResponseDto fromEntity(Meeting meeting) {
        MeetingCreatorDto creatorDto = null;
        if (meeting.getCreatedBy() != null) {
            creatorDto = MeetingCreatorDto.builder()
                    .id(meeting.getCreatedBy().getId())
                    .fullName(meeting.getCreatedBy().getFullName())
                    .email(meeting.getCreatedBy().getEmail())
                    .build();
        }

        return MeetingResponseDto.builder()
                .id(meeting.getId())
                .organizationId(meeting.getOrganization() != null ? meeting.getOrganization().getId() : null)
                .title(meeting.getTitle())
                .description(meeting.getDescription())
                .meetingUrl(meeting.getMeetingUrl())
                .platform(meeting.getPlatform())
                .status(meeting.getStatus())
                .scheduledAt(meeting.getScheduledAt())
                .startedAt(meeting.getStartedAt())
                .endedAt(meeting.getEndedAt())
                .createdBy(creatorDto)
                .createdAt(meeting.getCreatedAt())
                .updatedAt(meeting.getUpdatedAt())
                .build();
    }
}

