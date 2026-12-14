package standnote_backend.storage.provider;

import standnote_backend.storage.enums.StorageProviderType;

import java.io.InputStream;
import java.time.Duration;
import java.util.List;

public interface ObjectStorageProvider {

    void uploadObject(String bucket, String objectKey, byte[] data, String contentType, long contentLength);

    void uploadObject(String bucket, String objectKey, InputStream inputStream, String contentType, long contentLength);

    InputStream getObjectStream(String bucket, String objectKey);

    String generatePresignedDownloadUrl(String bucket, String objectKey, Duration expiration);

    void deleteObject(String bucket, String objectKey);

    boolean objectExists(String bucket, String objectKey);

    long getObjectSize(String bucket, String objectKey);

    String createMultipartUpload(String bucket, String objectKey, String contentType);

    String generatePresignedUploadPartUrl(
            String bucket,
            String objectKey,
            String uploadId,
            int partNumber,
            long contentLength,
            Duration expiration
    );

    List<UploadedPartInfo> listUploadedParts(String bucket, String objectKey, String uploadId);

    void completeMultipartUpload(
            String bucket,
            String objectKey,
            String uploadId,
            List<CompletedPartInfo> parts
    );

    void abortMultipartUpload(String bucket, String objectKey, String uploadId);

    StorageProviderType getProviderType();

    record CompletedPartInfo(int partNumber, String eTag) {}

    record UploadedPartInfo(int partNumber, String eTag, long sizeBytes) {}
}

