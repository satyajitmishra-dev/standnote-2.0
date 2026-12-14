package standnote_backend.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudioDownloadResponseDto {
    private UUID recordingSessionId;
    private String downloadUrl;
    private Long expiresInSeconds;
    private String contentType;
    private String fileName;
}

