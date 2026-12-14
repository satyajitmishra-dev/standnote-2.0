package standnote_backend.storage.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InitiateMultipartUploadRequestDto {

    @NotBlank(message = "File name is required")
    private String fileName;

    @NotBlank(message = "Content type is required")
    private String contentType;

    @Positive(message = "File size must be positive")
    private long fileSizeBytes;

    @Min(value = 5242880, message = "Part size must be at least 5 MB")
    private long partSizeBytes = 10_485_760L; // 10 MB default

    private String idempotencyKey;
}
