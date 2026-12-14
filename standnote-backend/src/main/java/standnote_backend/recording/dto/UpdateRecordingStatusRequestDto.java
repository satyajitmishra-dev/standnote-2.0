package standnote_backend.recording.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import standnote_backend.recording.enums.RecordingStatus;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRecordingStatusRequestDto {

    @NotNull(message = "Recording status is required")
    private RecordingStatus status;

    @Size(max = 255, message = "File name must not exceed 255 characters")
    private String fileName;

    @Size(max = 100, message = "MIME type must not exceed 100 characters")
    private String mimeType;

    @PositiveOrZero(message = "File size bytes must be non-negative")
    private Long fileSizeBytes;
}

