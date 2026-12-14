package standnote_backend.recording.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.enums.RecordingStatus;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordingSessionResponseDto {

    private UUID id;
    private UUID meetingId;
    private UUID organizationId;
    private RecordingStatus status;
    private Instant startedAt;
    private Instant stoppedAt;
    private Long durationSeconds;
    private String fileName;
    private String mimeType;
    private Long fileSizeBytes;
    private RecordingCreatorDto createdBy;
    private Instant createdAt;
    private Instant updatedAt;

    public static RecordingSessionResponseDto fromEntity(RecordingSession session) {
        RecordingCreatorDto creatorDto = null;
        if (session.getCreatedBy() != null) {
            creatorDto = RecordingCreatorDto.builder()
                    .id(session.getCreatedBy().getId())
                    .fullName(session.getCreatedBy().getFullName())
                    .email(session.getCreatedBy().getEmail())
                    .build();
        }

        return RecordingSessionResponseDto.builder()
                .id(session.getId())
                .meetingId(session.getMeeting() != null ? session.getMeeting().getId() : null)
                .organizationId(session.getOrganization() != null ? session.getOrganization().getId() : null)
                .status(session.getStatus())
                .startedAt(session.getStartedAt())
                .stoppedAt(session.getStoppedAt())
                .durationSeconds(session.getDurationSeconds())
                .fileName(session.getFileName())
                .mimeType(session.getMimeType())
                .fileSizeBytes(session.getFileSizeBytes())
                .createdBy(creatorDto)
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .build();
    }
}

