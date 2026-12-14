package standnote_backend.storage.provider;

import standnote_backend.storage.enums.StorageProviderType;

import java.io.InputStream;
import java.time.Duration;

public interface ObjectStorageProvider {

    void uploadObject(String bucket, String objectKey, byte[] data, String contentType, long contentLength);

    void uploadObject(String bucket, String objectKey, InputStream inputStream, String contentType, long contentLength);

    InputStream getObjectStream(String bucket, String objectKey);

    String generatePresignedDownloadUrl(String bucket, String objectKey, Duration expiration);

    void deleteObject(String bucket, String objectKey);

    boolean objectExists(String bucket, String objectKey);

    StorageProviderType getProviderType();
}

