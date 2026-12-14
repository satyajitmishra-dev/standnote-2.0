package standnote_backend.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.storage.entity.AudioAsset;
import standnote_backend.storage.enums.StorageProviderType;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudioAssetResponseDto {

    private UUID id;
    private UUID recordingSessionId;
    private StorageProviderType storageProvider;
    private String bucketName;
    private String objectKey;
    private String originalFileName;
    private String contentType;
    private Long fileSizeBytes;
    private String checksumSha256;
    private Instant uploadedAt;

    public static AudioAssetResponseDto fromEntity(AudioAsset asset) {
        return AudioAssetResponseDto.builder()
                .id(asset.getId())
                .recordingSessionId(asset.getRecordingSession() != null ? asset.getRecordingSession().getId() : null)
                .storageProvider(asset.getStorageProvider())
                .bucketName(asset.getBucketName())
                .objectKey(asset.getObjectKey())
                .originalFileName(asset.getOriginalFileName())
                .contentType(asset.getContentType())
                .fileSizeBytes(asset.getFileSizeBytes())
                .checksumSha256(asset.getChecksumSha256())
                .uploadedAt(asset.getUploadedAt())
                .build();
    }
}

