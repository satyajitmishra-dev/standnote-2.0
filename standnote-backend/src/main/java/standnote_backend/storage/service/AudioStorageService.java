package standnote_backend.storage.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import standnote_backend.storage.config.StorageProperties;
import standnote_backend.storage.enums.StorageProviderType;
import standnote_backend.storage.provider.ObjectStorageProvider;

import java.io.InputStream;
import java.time.Duration;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioStorageService {

    private final ObjectStorageProvider objectStorageProvider;
    private final StorageProperties storageProperties;

    /**
     * Builds a structured, server-governed object key ensuring organization and meeting boundary isolation.
     * Pattern: organizations/{organizationId}/meetings/{meetingId}/recordings/{recordingId}/audio.{extension}
     */
    public String generateObjectKey(UUID organizationId, UUID meetingId, UUID recordingId, String extension) {
        String cleanExt = extension != null && !extension.isBlank() ? extension.toLowerCase() : "webm";
        if (cleanExt.startsWith(".")) {
            cleanExt = cleanExt.substring(1);
        }
        return String.format("organizations/%s/meetings/%s/recordings/%s/audio.%s",
                organizationId, meetingId, recordingId, cleanExt);
    }

    public void putObject(String objectKey, InputStream inputStream, String contentType, long contentLength) {
        String bucket = storageProperties.getBucket();
        objectStorageProvider.uploadObject(bucket, objectKey, inputStream, contentType, contentLength);
    }

    public InputStream getAudioStream(String objectKey) {
        String bucket = storageProperties.getBucket();
        return objectStorageProvider.getObjectStream(bucket, objectKey);
    }

    public String createSignedDownloadUrl(String objectKey) {
        String bucket = storageProperties.getBucket();
        Duration expiration = Duration.ofMinutes(storageProperties.getPresignedUrlExpirationMinutes());
        return objectStorageProvider.generatePresignedDownloadUrl(bucket, objectKey, expiration);
    }

    public void removeObject(String objectKey) {
        String bucket = storageProperties.getBucket();
        objectStorageProvider.deleteObject(bucket, objectKey);
    }

    public boolean doesObjectExist(String objectKey) {
        String bucket = storageProperties.getBucket();
        return objectStorageProvider.objectExists(bucket, objectKey);
    }

    public String getBucketName() {
        return storageProperties.getBucket();
    }

    public StorageProviderType getProviderType() {
        return objectStorageProvider.getProviderType();
    }

    public int getExpirationMinutes() {
        return storageProperties.getPresignedUrlExpirationMinutes();
    }
}

