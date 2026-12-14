package standnote_backend.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingSearchResponseDto {
    private UUID meetingId;
    private UUID organizationId;
    private String title;
    private String description;
    private String meetingUrl;
    private MeetingPlatform platform;
    private MeetingStatus status;
    private Instant scheduledAt;
    private Instant startedAt;
    private Instant endedAt;
    private UUID createdById;
    private String createdByName;
    private Instant createdAt;
    private Instant updatedAt;

    public static MeetingSearchResponseDto fromEntity(Meeting meeting) {
        return MeetingSearchResponseDto.builder()
                .meetingId(meeting.getId())
                .organizationId(meeting.getOrganization() != null ? meeting.getOrganization().getId() : null)
                .title(meeting.getTitle())
                .description(meeting.getDescription())
                .meetingUrl(meeting.getMeetingUrl())
                .platform(meeting.getPlatform())
                .status(meeting.getStatus())
                .scheduledAt(meeting.getScheduledAt())
                .startedAt(meeting.getStartedAt())
                .endedAt(meeting.getEndedAt())
                .createdById(meeting.getCreatedBy() != null ? meeting.getCreatedBy().getId() : null)
                .createdByName(meeting.getCreatedBy() != null ? meeting.getCreatedBy().getFullName() : null)
                .createdAt(meeting.getCreatedAt())
                .updatedAt(meeting.getUpdatedAt())
                .build();
    }
}
