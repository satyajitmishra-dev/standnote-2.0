package standnote_backend.storage.provider;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.AbortMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompletedMultipartUpload;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.CreateMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ListPartsRequest;
import software.amazon.awssdk.services.s3.model.ListPartsResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.UploadPartRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedUploadPartRequest;
import software.amazon.awssdk.services.s3.presigner.model.UploadPartPresignRequest;
import standnote_backend.storage.enums.StorageProviderType;
import standnote_backend.storage.exception.StorageOperationException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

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
    public long getObjectSize(String bucket, String objectKey) {
        try {
            HeadObjectResponse head = s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build());
            return head.contentLength() != null ? head.contentLength() : 0L;
        } catch (Exception ex) {
            log.error("Failed to read object metadata from R2: bucket={}, key={}, error={}", bucket, objectKey, ex.getMessage());
            throw new StorageOperationException("Failed to verify audio object metadata in storage", ex);
        }
    }

    @Override
    public String createMultipartUpload(String bucket, String objectKey, String contentType) {
        try {
            var response = s3Client.createMultipartUpload(CreateMultipartUploadRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(contentType)
                    .build());
            return response.uploadId();
        } catch (Exception ex) {
            log.error("Failed to initiate multipart upload in R2: bucket={}, key={}, error={}", bucket, objectKey, ex.getMessage());
            throw new StorageOperationException("Failed to initiate multipart upload: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String generatePresignedUploadPartUrl(
            String bucket,
            String objectKey,
            String uploadId,
            int partNumber,
            long contentLength,
            Duration expiration
    ) {
        try {
            UploadPartRequest partRequest = UploadPartRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .uploadId(uploadId)
                    .partNumber(partNumber)
                    .contentLength(contentLength)
                    .build();

            UploadPartPresignRequest presignRequest = UploadPartPresignRequest.builder()
                    .signatureDuration(expiration)
                    .uploadPartRequest(partRequest)
                    .build();

            PresignedUploadPartRequest presigned = s3Presigner.presignUploadPart(presignRequest);
            return presigned.url().toString();
        } catch (Exception ex) {
            log.error("Failed to generate presigned upload part URL: key={}, part={}, error={}",
                    objectKey, partNumber, ex.getMessage());
            throw new StorageOperationException("Failed to generate upload part URL", ex);
        }
    }

    @Override
    public List<UploadedPartInfo> listUploadedParts(String bucket, String objectKey, String uploadId) {
        try {
            List<UploadedPartInfo> allParts = new ArrayList<>();
            Integer nextMarker = null;
            do {
                ListPartsRequest.Builder req = ListPartsRequest.builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .uploadId(uploadId);
                if (nextMarker != null) {
                    req.partNumberMarker(nextMarker);
                }
                ListPartsResponse res = s3Client.listParts(req.build());
                if (res.parts() != null) {
                    for (var part : res.parts()) {
                        allParts.add(new UploadedPartInfo(
                                part.partNumber(),
                                part.eTag(),
                                part.size() != null ? part.size() : 0L
                        ));
                    }
                }
                nextMarker = Boolean.TRUE.equals(res.isTruncated()) ? res.nextPartNumberMarker() : null;
            } while (nextMarker != null);
            return allParts;
        } catch (Exception ex) {
            log.error("Failed to list uploaded parts in R2: key={}, uploadId={}, error={}",
                    objectKey, uploadId, ex.getMessage());
            throw new StorageOperationException("Failed to verify uploaded parts in storage", ex);
        }
    }

    @Override
    public void completeMultipartUpload(
            String bucket,
            String objectKey,
            String uploadId,
            List<CompletedPartInfo> parts
    ) {
        try {
            List<CompletedPart> completedParts = parts.stream()
                    .map(p -> CompletedPart.builder()
                            .partNumber(p.partNumber())
                            .eTag(p.eTag())
                            .build())
                    .toList();

            s3Client.completeMultipartUpload(CompleteMultipartUploadRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .uploadId(uploadId)
                    .multipartUpload(CompletedMultipartUpload.builder()
                            .parts(completedParts)
                            .build())
                    .build());
            log.info("Completed multipart upload in R2: bucket={}, key={}, parts={}",
                    bucket, objectKey, completedParts.size());
        } catch (Exception ex) {
            log.error("Failed to complete multipart upload in R2: key={}, uploadId={}, error={}",
                    objectKey, uploadId, ex.getMessage());
            throw new StorageOperationException("Failed to finalize multipart upload in storage", ex);
        }
    }

    @Override
    public void abortMultipartUpload(String bucket, String objectKey, String uploadId) {
        try {
            s3Client.abortMultipartUpload(AbortMultipartUploadRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .uploadId(uploadId)
                    .build());
            log.info("Aborted multipart upload in R2: bucket={}, key={}, uploadId={}", bucket, objectKey, uploadId);
        } catch (Exception ex) {
            log.warn("Failed to abort multipart upload in R2: key={}, uploadId={}, error={}",
                    objectKey, uploadId, ex.getMessage());
        }
    }

    @Override
    public StorageProviderType getProviderType() {
        return StorageProviderType.CLOUDFLARE_R2;
    }
}

