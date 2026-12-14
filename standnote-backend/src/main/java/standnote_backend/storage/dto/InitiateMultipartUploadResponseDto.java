package standnote_backend.storage.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class InitiateMultipartUploadResponseDto {
    private UUID uploadId;
    private String providerUploadId;
    private String objectKey;
    private long partSizeBytes;
    private int totalParts;
    private Instant expiresAt;
    private List<PresignedPartDto> parts;

    @Getter
    @Builder
    public static class PresignedPartDto {
        private int partNumber;
        private long expectedBytes;
        private String presignedUrl;
    }
}
