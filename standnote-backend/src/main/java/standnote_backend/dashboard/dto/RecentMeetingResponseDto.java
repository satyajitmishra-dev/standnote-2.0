package standnote_backend.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import standnote_backend.meeting.enums.MeetingPlatform;
import standnote_backend.meeting.enums.MeetingStatus;
import standnote_backend.recording.enums.RecordingStatus;
import standnote_backend.transcription.enums.TranscriptionStatus;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentMeetingResponseDto {
    private UUID meetingId;
    private String title;
    private MeetingStatus status;
    private MeetingPlatform platform;
    private Instant scheduledAt;
    private Instant createdAt;
    private boolean hasSummary;
    private boolean hasRecording;
    private RecordingStatus recordingStatus;
    private TranscriptionStatus transcriptionStatus;
}
