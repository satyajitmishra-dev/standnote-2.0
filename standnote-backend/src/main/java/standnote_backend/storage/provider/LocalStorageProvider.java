package standnote_backend.storage.provider;

import lombok.extern.slf4j.Slf4j;
import standnote_backend.storage.enums.StorageProviderType;
import standnote_backend.storage.exception.StorageOperationException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Slf4j
public class LocalStorageProvider implements ObjectStorageProvider {

    private final Path rootDir;

    public LocalStorageProvider() {
        this.rootDir = Paths.get(System.getProperty("java.io.tmpdir"), "standnote-storage");
        try {
            Files.createDirectories(rootDir);
            log.info("Initialized Local Object Storage Provider at: {}", rootDir.toAbsolutePath());
        } catch (Exception ex) {
            log.error("Failed to initialize local storage directory: {}", ex.getMessage());
        }
    }

    @Override
    public void uploadObject(String bucket, String objectKey, byte[] data, String contentType, long contentLength) {
        uploadObject(bucket, objectKey, new ByteArrayInputStream(data), contentType, contentLength);
    }

    @Override
    public void uploadObject(String bucket, String objectKey, InputStream inputStream, String contentType, long contentLength) {
        try {
            Path targetFile = resolvePath(bucket, objectKey);
            Files.createDirectories(targetFile.getParent());
            Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            log.info("Saved object locally: {}", targetFile.toAbsolutePath());
        } catch (Exception ex) {
            log.error("Failed to write local object: {}", ex.getMessage());
            throw new StorageOperationException("Failed to save audio object locally: " + ex.getMessage(), ex);
        }
    }

    @Override
    public InputStream getObjectStream(String bucket, String objectKey) {
        try {
            Path targetFile = resolvePath(bucket, objectKey);
            if (!Files.exists(targetFile)) {
                throw new StorageOperationException("Audio object not found at path: " + targetFile.toAbsolutePath());
            }
            return Files.newInputStream(targetFile);
        } catch (StorageOperationException e) {
            throw e;
        } catch (Exception ex) {
            log.error("Failed to read local object: {}", ex.getMessage());
            throw new StorageOperationException("Failed to read audio object locally: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String generatePresignedDownloadUrl(String bucket, String objectKey, Duration expiration) {
        // Generates an authenticated local direct download endpoint reference
        return "/api/v1/storage/local-download?key=" + objectKey;
    }

    @Override
    public void deleteObject(String bucket, String objectKey) {
        try {
            Path targetFile = resolvePath(bucket, objectKey);
            Files.deleteIfExists(targetFile);
            log.info("Deleted local object: {}", targetFile.toAbsolutePath());
        } catch (Exception ex) {
            log.warn("Failed to delete local object key={}: {}", objectKey, ex.getMessage());
        }
    }

    @Override
    public boolean objectExists(String bucket, String objectKey) {
        Path targetFile = resolvePath(bucket, objectKey);
        return Files.exists(targetFile);
    }

    @Override
    public long getObjectSize(String bucket, String objectKey) {
        try {
            Path targetFile = resolvePath(bucket, objectKey);
            return Files.exists(targetFile) ? Files.size(targetFile) : 0L;
        } catch (Exception ex) {
            throw new StorageOperationException("Failed to read local file size", ex);
        }
    }

    @Override
    public String createMultipartUpload(String bucket, String objectKey, String contentType) {
        throw new StorageOperationException("Direct-to-R2 multipart upload requires Cloudflare R2 configuration.");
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
        throw new StorageOperationException("Direct-to-R2 multipart upload requires Cloudflare R2 configuration.");
    }

    @Override
    public List<UploadedPartInfo> listUploadedParts(String bucket, String objectKey, String uploadId) {
        return Collections.emptyList();
    }

    @Override
    public void completeMultipartUpload(
            String bucket,
            String objectKey,
            String uploadId,
            List<CompletedPartInfo> parts
    ) {
        throw new StorageOperationException("Direct-to-R2 multipart upload requires Cloudflare R2 configuration.");
    }

    @Override
    public void abortMultipartUpload(String bucket, String objectKey, String uploadId) {
        // No-op for local storage
    }

    @Override
    public StorageProviderType getProviderType() {
        return StorageProviderType.LOCAL_STORAGE;
    }

    private Path resolvePath(String bucket, String objectKey) {
        // Sanitize path against directory traversal
        String safeKey = objectKey.replace("..", "_");
        return rootDir.resolve(bucket).resolve(safeKey);
    }
}

