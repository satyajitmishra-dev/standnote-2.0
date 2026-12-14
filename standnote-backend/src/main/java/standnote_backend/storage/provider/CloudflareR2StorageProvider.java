package standnote_backend.storage.provider;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import standnote_backend.storage.enums.StorageProviderType;
import standnote_backend.storage.exception.StorageOperationException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Duration;

@Slf4j
public class CloudflareR2StorageProvider implements ObjectStorageProvider {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    public CloudflareR2StorageProvider(S3Client s3Client, S3Presigner s3Presigner) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        log.info("Initialized Cloudflare R2 Object Storage Provider (S3-compatible API)");
    }

    @Override
    public void uploadObject(String bucket, String objectKey, byte[] data, String contentType, long contentLength) {
        uploadObject(bucket, objectKey, new ByteArrayInputStream(data), contentType, contentLength);
    }

    @Override
    public void uploadObject(String bucket, String objectKey, InputStream inputStream, String contentType, long contentLength) {
        try {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(contentType)
                    .contentLength(contentLength)
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromInputStream(inputStream, contentLength));
            log.info("Uploaded object to R2: bucket={}, key={}, size={}", bucket, objectKey, contentLength);
        } catch (Exception ex) {
            log.error("Failed to upload object to R2: bucket={}, key={}, error={}", bucket, objectKey, ex.getMessage());
            throw new StorageOperationException("Failed to upload audio object to cloud storage: " + ex.getMessage(), ex);
        }
    }

    @Override
    public InputStream getObjectStream(String bucket, String objectKey) {
        try {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();
            return s3Client.getObject(getRequest);
        } catch (Exception ex) {
            log.error("Failed to retrieve object stream from R2: bucket={}, key={}, error={}", bucket, objectKey, ex.getMessage());
            throw new StorageOperationException("Failed to read audio object from cloud storage: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String generatePresignedDownloadUrl(String bucket, String objectKey, Duration expiration) {
        try {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(expiration)
                    .getObjectRequest(getRequest)
                    .build();

            PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(presignRequest);
            return presigned.url().toString();
        } catch (Exception ex) {
            log.error("Failed to generate presigned download URL for key={}: error={}", objectKey, ex.getMessage());
            throw new StorageOperationException("Failed to generate secure download URL", ex);
        }
    }

    @Override
    public void deleteObject(String bucket, String objectKey) {
        try {
            DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();

            s3Client.deleteObject(deleteRequest);
            log.info("Deleted object from R2: bucket={}, key={}", bucket, objectKey);
        } catch (Exception ex) {
            log.error("Failed to delete object from R2: bucket={}, key={}, error={}", bucket, objectKey, ex.getMessage());
            throw new StorageOperationException("Failed to delete audio object from cloud storage: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean objectExists(String bucket, String objectKey) {
        try {
            HeadObjectRequest headRequest = HeadObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();

            s3Client.headObject(headRequest);
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (Exception ex) {
            log.warn("Error checking existence of key={}: {}", objectKey, ex.getMessage());
            return false;
        }
    }

    @Override
    public StorageProviderType getProviderType() {
        return StorageProviderType.CLOUDFLARE_R2;
    }
}

