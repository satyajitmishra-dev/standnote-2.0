package standnote_backend.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.recording.enums.RecordingStatus;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudioUploadResponseDto {
    private UUID recordingSessionId;
    private RecordingStatus status;
    private AudioAssetResponseDto asset;
    private String message;
}

