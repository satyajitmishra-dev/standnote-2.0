package standnote_backend.storage.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.entity.UploadReservation;
import standnote_backend.billing.enums.UploadMode;
import standnote_backend.billing.enums.UploadReservationStatus;
import standnote_backend.billing.service.StorageQuotaService;
import standnote_backend.billing.service.SubscriptionPlanService;
import standnote_backend.billing.service.SubscriptionService;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.processing.service.MeetingProcessingService;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.enums.RecordingStatus;
import standnote_backend.recording.exception.InvalidRecordingLifecycleException;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.service.TenantSecurityService;
import standnote_backend.storage.dto.AudioAssetResponseDto;
import standnote_backend.storage.dto.AudioDownloadResponseDto;
import standnote_backend.storage.dto.AudioUploadResponseDto;
import standnote_backend.storage.entity.AudioAsset;
import standnote_backend.storage.exception.StorageOperationException;
import standnote_backend.storage.repository.AudioAssetRepository;

import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioUploadService {

    private final RecordingSessionRepository recordingSessionRepository;
    private final AudioAssetRepository audioAssetRepository;
    private final AudioStorageService audioStorageService;
    private final AudioValidationService audioValidationService;
    private final TenantSecurityService tenantSecurityService;
    private final MeetingProcessingService meetingProcessingService;
    private final SubscriptionService subscriptionService;
    private final SubscriptionPlanService planService;
    private final StorageQuotaService storageQuotaService;

    /**
     * Orchestrates secure audio upload:
     * 1. Authorization and tenant isolation
     * 2. Content validation & magic-byte format detection
     * 3. SHA-256 integrity calculation
     * 4. Server-controlled object key generation
     * 5. Object storage upload (Cloudflare R2)
     * 6. Metadata persistence and compensating cleanup on failure
     */
    public AudioUploadResponseDto uploadAudio(UUID recordingId, UUID currentUserId, MultipartFile file) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = session.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: you do not have permission to upload audio for this recording");
        }

        // State validation: active RECORDING must be stopped first; CREATED is valid for direct file uploads
        RecordingStatus currentStatus = session.getStatus();
        if (currentStatus == RecordingStatus.RECORDING) {
            throw new InvalidRecordingLifecycleException(
                    "Cannot upload audio for session in status " + currentStatus + ". Recording must be stopped first.");
        }
        if (currentStatus == RecordingStatus.CANCELLED) {
            throw new InvalidRecordingLifecycleException("Cannot upload audio for a cancelled recording session");
        }
        if (currentStatus == RecordingStatus.CREATED && session.getStoppedAt() == null) {
            session.setStoppedAt(Instant.now());
        }

        // Validate file, detect content type
        String contentType = audioValidationService.validateAndDetectContentType(file);

        UUID meetingId = session.getMeeting().getId();
        String extension = determineExtension(file.getOriginalFilename(), contentType);
        String objectKey = audioStorageService.generateObjectKey(orgId, meetingId, recordingId, extension);

        User billingUser = subscriptionService.resolveBillingUserForOrganization(orgId);
        Subscription activeSub = subscriptionService.getOrRefreshCurrentSubscription(billingUser);
        SubscriptionPlan activePlan = planService.getPlan(activeSub.getPlanCode());

        UploadReservation reservation = storageQuotaService.reserveStorage(
                billingUser,
                session.getOrganization(),
                session,
                objectKey,
                file.getSize(),
                UploadMode.BACKEND_SINGLE,
                "single_" + recordingId + "_" + UUID.randomUUID()
        );

        // Mark UPLOADING
        session.setStatus(RecordingStatus.UPLOADING);
        recordingSessionRepository.save(session);

        boolean storageUploaded = false;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream rawStream = file.getInputStream();
                 DigestInputStream digestStream = new DigestInputStream(rawStream, digest)) {
                audioStorageService.putObject(objectKey, digestStream, contentType, file.getSize());
            }
            storageUploaded = true;
            String checksumSha256 = HexFormat.of().formatHex(digest.digest());

            long verifiedBytes = audioStorageService.getObjectSize(objectKey);
            if (verifiedBytes <= 0) {
                verifiedBytes = file.getSize();
            }

            Instant now = Instant.now();
            // Persist audio asset metadata
            AudioAsset asset = audioAssetRepository.findByRecordingSessionId(recordingId)
                    .orElseGet(AudioAsset::new);

            asset.setRecordingSession(session);
            asset.setStorageProvider(audioStorageService.getProviderType());
            asset.setBucketName(audioStorageService.getBucketName());
            asset.setObjectKey(objectKey);
            asset.setOriginalFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "audio." + extension);
            asset.setContentType(contentType);
            asset.setFileSizeBytes(verifiedBytes);
            asset.setChecksumSha256(checksumSha256);
            asset.setUploadedAt(now);
            asset.setDeletionStatus("ACTIVE");
            asset.setDeletedAt(null);
            asset.setRetentionExpiresAt(now.plus(activePlan.getRetentionDays(), ChronoUnit.DAYS));

            audioAssetRepository.save(asset);
            storageQuotaService.confirmReservation(reservation.getId(), verifiedBytes);

            // Finalize recording session
            session.setStatus(RecordingStatus.UPLOADED);
            session.setFileName(asset.getOriginalFileName());
            session.setMimeType(contentType);
            session.setFileSizeBytes(verifiedBytes);
            recordingSessionRepository.save(session);

            meetingProcessingService.enqueueTranscriptionForUploadedRecording(
                    session, currentUserId, checksumSha256);

            log.info("Audio upload and metadata persistence completed successfully: recordingId={}, objectKey={}",
                    recordingId, objectKey);

            return AudioUploadResponseDto.builder()
                    .recordingSessionId(recordingId)
                    .status(RecordingStatus.UPLOADED)
                    .asset(AudioAssetResponseDto.fromEntity(asset))
                    .message("Audio uploaded and verified successfully")
                    .build();

        } catch (Exception ex) {
            log.error("Audio upload failed for recordingId={}, objectKey={}: {}", recordingId, objectKey, ex.getMessage());

            // Compensating transaction: remove orphaned storage object if DB failed
            if (storageUploaded) {
                try {
                    audioStorageService.removeObject(objectKey);
                    log.info("Compensating cleanup succeeded for orphaned object: {}", objectKey);
                } catch (Exception cleanupEx) {
                    log.warn("Compensating cleanup failed for key={}: {}", objectKey, cleanupEx.getMessage());
                }
            }

            session.setStatus(RecordingStatus.FAILED);
            recordingSessionRepository.save(session);
            storageQuotaService.releaseReservation(reservation.getId(), UploadReservationStatus.ABORTED);

            throw new StorageOperationException("Audio upload operation failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * Generates a short-lived signed download URL for authorized users.
     */
    @Transactional(readOnly = true)
    public AudioDownloadResponseDto getDownloadUrl(UUID recordingId, UUID currentUserId) {
        AudioAsset asset = audioAssetRepository.findByRecordingSessionIdWithSessionDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Audio asset not found for this recording"));

        UUID orgId = asset.getRecordingSession().getOrganization().getId();
        tenantSecurityService.requireMembership(orgId, currentUserId);

        String signedUrl = audioStorageService.createSignedDownloadUrl(asset.getObjectKey());
        long expiresInSeconds = (long) audioStorageService.getExpirationMinutes() * 60;

        return AudioDownloadResponseDto.builder()
                .recordingSessionId(recordingId)
                .downloadUrl(signedUrl)
                .expiresInSeconds(expiresInSeconds)
                .contentType(asset.getContentType())
                .fileName(asset.getOriginalFileName())
                .build();
    }

    /**
     * Deletes the audio file from object storage and removes asset metadata.
     */
    @Transactional
    public void deleteAudio(UUID recordingId, UUID currentUserId) {
        AudioAsset asset = audioAssetRepository.findByRecordingSessionIdWithSessionDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Audio asset not found for this recording"));

        RecordingSession session = asset.getRecordingSession();
        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);

        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = session.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;

        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to delete audio");
        }

        String objectKey = asset.getObjectKey();
        long assetBytes = asset.getFileSizeBytes() != null ? asset.getFileSizeBytes() : 0L;
        User billingUser = subscriptionService.resolveBillingUserForOrganization(orgId);

        // Two-phase deletion: mark PENDING_DELETION, confirm R2 deletion, then release quota
        asset.setDeletionStatus("PENDING_DELETION");
        audioAssetRepository.save(asset);

        audioStorageService.removeObject(objectKey);
        if (audioStorageService.doesObjectExist(objectKey)) {
            throw new StorageOperationException("Failed to confirm object deletion in cloud storage");
        }

        // Remove metadata and decrement used storage exactly once
        audioAssetRepository.delete(asset);
        storageQuotaService.releaseStorageOnDeletion(billingUser.getId(), assetBytes);

        // Update recording session
        session.setFileName(null);
        session.setMimeType(null);
        session.setFileSizeBytes(null);
        session.setStatus(RecordingStatus.STOPPED);
        recordingSessionRepository.save(session);

        log.info("Audio asset metadata deleted and session reset to STOPPED: recordingId={}", recordingId);
    }

    private String determineExtension(String filename, String contentType) {
        if (filename != null && filename.contains(".")) {
            String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
            if (!ext.isBlank()) return ext;
        }
        if (contentType.contains("webm")) return "webm";
        if (contentType.contains("wav")) return "wav";
        if (contentType.contains("mp4") || contentType.contains("m4a")) return "m4a";
        if (contentType.contains("mpeg") || contentType.contains("mp3")) return "mp3";
        if (contentType.contains("ogg")) return "ogg";
        return "webm";
    }
}

