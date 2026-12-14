package standnote_backend.storage.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class CompleteMultipartUploadRequestDto {

    @NotEmpty(message = "Completed parts are required")
    @Valid
    private List<CompletedPartDto> parts;

    private String checksumSha256;

    @Getter
    @Setter
    public static class CompletedPartDto {
        @Min(1)
        private int partNumber;

        @NotBlank
        private String eTag;
    }
}
