package standnote_backend.transcription.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartTranscriptionRequestDto {

    @Size(max = 20, message = "Language code must not exceed 20 characters")
    private String language;

    @Size(max = 1000, message = "Prompt must not exceed 1000 characters")
    private String prompt;
}

