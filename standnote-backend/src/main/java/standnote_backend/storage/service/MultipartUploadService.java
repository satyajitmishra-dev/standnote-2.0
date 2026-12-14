package standnote_backend.storage.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.billing.entity.Subscription;
import standnote_backend.billing.entity.SubscriptionPlan;
import standnote_backend.billing.entity.UploadReservation;
import standnote_backend.billing.enums.UploadMode;
import standnote_backend.billing.enums.UploadReservationStatus;
import standnote_backend.billing.repository.UploadReservationRepository;
import standnote_backend.billing.service.StorageQuotaService;
import standnote_backend.billing.service.SubscriptionPlanService;
import standnote_backend.billing.service.SubscriptionService;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.processing.service.MeetingProcessingService;
import standnote_backend.recording.entity.RecordingSession;
import standnote_backend.recording.enums.RecordingStatus;
import standnote_backend.recording.exception.InvalidRecordingLifecycleException;
import standnote_backend.recording.repository.RecordingSessionRepository;
import standnote_backend.service.TenantSecurityService;
import standnote_backend.storage.dto.AudioAssetResponseDto;
import standnote_backend.storage.dto.AudioUploadResponseDto;
import standnote_backend.storage.dto.CompleteMultipartUploadRequestDto;
import standnote_backend.storage.dto.InitiateMultipartUploadRequestDto;
import standnote_backend.storage.dto.InitiateMultipartUploadResponseDto;
import standnote_backend.storage.entity.AudioAsset;
import standnote_backend.storage.exception.InvalidAudioFormatException;
import standnote_backend.storage.provider.ObjectStorageProvider;
import standnote_backend.storage.repository.AudioAssetRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MultipartUploadService {

    private static final long MIN_PART_SIZE = 5L * 1024 * 1024; // 5 MB (S3 minimum)
    private static final int MAX_PARTS = 1000;
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "audio/webm", "video/webm", "audio/wav", "audio/x-wav",
            "audio/mpeg", "audio/mp3", "audio/mp4", "audio/x-m4a", "video/mp4", "audio/ogg"
    );

    private final RecordingSessionRepository recordingSessionRepository;
    private final TenantSecurityService tenantSecurityService;
    private final SubscriptionService subscriptionService;
    private final SubscriptionPlanService planService;
    private final StorageQuotaService storageQuotaService;
    private final AudioStorageService audioStorageService;
    private final AudioAssetRepository audioAssetRepository;
    private final UploadReservationRepository reservationRepository;
    private final MeetingProcessingService meetingProcessingService;

    public InitiateMultipartUploadResponseDto initiateUpload(
            UUID recordingId,
            UUID currentUserId,
            InitiateMultipartUploadRequestDto request
    ) {
        RecordingSession session = recordingSessionRepository.findByIdWithDetails(recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recording session not found"));

        UUID orgId = session.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = session.getCreatedBy().getId().equals(currentUserId) && member.getRole() != OrganizationRole.VIEWER;
        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: insufficient permissions to upload audio");
        }

        if (session.getStatus() == RecordingStatus.RECORDING || session.getStatus() == RecordingStatus.CANCELLED) {
            throw new InvalidRecordingLifecycleException(
                    "Cannot initiate upload for recording in status " + session.getStatus());
        }

        String normalizedMime = normalizeAndValidateMime(request.getContentType());
        String extension = extractSafeExtension(request.getFileName(), normalizedMime);
        long partSize = Math.max(MIN_PART_SIZE, request.getPartSizeBytes());
        int totalParts = (int) Math.ceil((double) request.getFileSizeBytes() / partSize);
        if (totalParts < 1 || totalParts > MAX_PARTS) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Part count must be between 1 and " + MAX_PARTS + ". Increase partSizeBytes.");
        }

        String objectKey = audioStorageService.generateObjectKey(
                orgId, session.getMeeting().getId(), recordingId, extension);
        User billingUser = subscriptionService.resolveBillingUserForOrganization(orgId);

        String idempotencyKey = (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank())
                ? request.getIdempotencyKey().trim()
                : "mp_" + recordingId + "_" + UUID.randomUUID();

        // Short atomic DB transaction to reserve storage quota
        UploadReservation reservation = storageQuotaService.reserveStorage(
                billingUser,
                session.getOrganization(),
                session,
                objectKey,
                request.getFileSizeBytes(),
                UploadMode.DIRECT_MULTIPART,
                idempotencyKey
        );

        String providerUploadId = reservation.getProviderUploadId();
        try {
            if (providerUploadId == null || providerUploadId.isBlank()) {
                providerUploadId = audioStorageService.createMultipartUpload(objectKey, normalizedMime);
                reservation.setProviderUploadId(providerUploadId);
                reservation.setStatus(UploadReservationStatus.UPLOADING);
                reservationRepository.save(reservation);
            }

            session.setStatus(RecordingStatus.UPLOADING);
            session.setFileName(sanitizeFileName(request.getFileName()));
            session.setMimeType(normalizedMime);
            recordingSessionRepository.save(session);

            List<InitiateMultipartUploadResponseDto.PresignedPartDto> presignedParts = new ArrayList<>();
            long remaining = request.getFileSizeBytes();
            for (int partNum = 1; partNum <= totalParts; partNum++) {
                long expectedPartBytes = Math.min(partSize, remaining);
                String url = audioStorageService.createPresignedUploadPartUrl(
                        objectKey, providerUploadId, partNum, expectedPartBytes);
                presignedParts.add(InitiateMultipartUploadResponseDto.PresignedPartDto.builder()
                        .partNumber(partNum)
                        .expectedBytes(expectedPartBytes)
                        .presignedUrl(url)
                        .build());
                remaining -= expectedPartBytes;
            }

            return InitiateMultipartUploadResponseDto.builder()
                    .uploadId(reservation.getId())
                    .providerUploadId(providerUploadId)
                    .objectKey(objectKey)
                    .partSizeBytes(partSize)
                    .totalParts(totalParts)
                    .expiresAt(reservation.getExpiresAt())
                    .parts(presignedParts)
                    .build();
        } catch (Exception ex) {
            if (providerUploadId != null && !providerUploadId.isBlank()) {
                audioStorageService.abortMultipartUpload(objectKey, providerUploadId);
            }
            storageQuotaService.releaseReservation(reservation.getId(), UploadReservationStatus.ABORTED);
            throw ex;
        }
    }

    public List<InitiateMultipartUploadResponseDto.PresignedPartDto> refreshPartUrls(
            UUID recordingId,
            UUID uploadId,
            UUID currentUserId,
            List<Integer> partNumbers
    ) {
        UploadReservation reservation = getAuthorizedReservation(recordingId, uploadId, currentUserId);
        if (reservation.getStatus() != UploadReservationStatus.RESERVED
                && reservation.getStatus() != UploadReservationStatus.UPLOADING) {
            throw new ApiException(HttpStatus.CONFLICT, "Upload session is no longer active");
        }

        long partSize = MIN_PART_SIZE * 2; // 10 MB fallback
        return partNumbers.stream()
                .distinct()
                .filter(p -> p >= 1 && p <= MAX_PARTS)
                .map(partNum -> {
                    long expectedBytes = Math.min(partSize, reservation.getRequestedBytes());
                    String url = audioStorageService.createPresignedUploadPartUrl(
                            reservation.getObjectKey(),
                            reservation.getProviderUploadId(),
                            partNum,
                            expectedBytes
                    );
                    return InitiateMultipartUploadResponseDto.PresignedPartDto.builder()
                            .partNumber(partNum)
                            .expectedBytes(expectedBytes)
                            .presignedUrl(url)
                            .build();
                })
                .toList();
    }

    @Transactional
    public AudioUploadResponseDto completeUpload(
            UUID recordingId,
            UUID uploadId,
            UUID currentUserId,
            CompleteMultipartUploadRequestDto request
    ) {
        UploadReservation reservation = getAuthorizedReservation(recordingId, uploadId, currentUserId);
        RecordingSession session = reservation.getRecordingSession();

        if (reservation.getStatus() == UploadReservationStatus.CONFIRMED) {
            AudioAsset existing = audioAssetRepository.findByRecordingSessionId(recordingId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Audio asset not found"));
            return AudioUploadResponseDto.builder()
                    .recordingSessionId(recordingId)
                    .status(RecordingStatus.UPLOADED)
                    .asset(AudioAssetResponseDto.fromEntity(existing))
                    .message("Audio upload already confirmed")
                    .build();
        }

        List<ObjectStorageProvider.UploadedPartInfo> uploadedParts = audioStorageService.listUploadedParts(
                reservation.getObjectKey(), reservation.getProviderUploadId());
        long sumPartsBytes = uploadedParts.stream().mapToLong(ObjectStorageProvider.UploadedPartInfo::sizeBytes).sum();

        Subscription sub = subscriptionService.getOrRefreshCurrentSubscription(reservation.getBillingUser());
        SubscriptionPlan plan = planService.getPlan(sub.getPlanCode());

        if (sumPartsBytes <= 0 || sumPartsBytes > plan.getMaxUploadBytes()) {
            audioStorageService.abortMultipartUpload(reservation.getObjectKey(), reservation.getProviderUploadId());
            storageQuotaService.releaseReservation(reservation.getId(), UploadReservationStatus.ABORTED);
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Uploaded file size violates plan limits and upload was aborted.");
        }

        List<ObjectStorageProvider.CompletedPartInfo> parts = request.getParts().stream()
                .sorted(Comparator.comparingInt(CompleteMultipartUploadRequestDto.CompletedPartDto::getPartNumber))
                .map(p -> new ObjectStorageProvider.CompletedPartInfo(p.getPartNumber(), p.getETag()))
                .toList();

        audioStorageService.completeMultipartUpload(
                reservation.getObjectKey(), reservation.getProviderUploadId(), parts);

        long verifiedObjectBytes = audioStorageService.getObjectSize(reservation.getObjectKey());
        if (verifiedObjectBytes <= 0) {
            verifiedObjectBytes = sumPartsBytes;
        }

        storageQuotaService.confirmReservation(reservation.getId(), verifiedObjectBytes);

        Instant now = Instant.now();
        Instant retentionExpiresAt = now.plus(plan.getRetentionDays(), ChronoUnit.DAYS);

        AudioAsset asset = audioAssetRepository.findByRecordingSessionId(recordingId)
                .orElseGet(AudioAsset::new);
        asset.setRecordingSession(session);
        asset.setStorageProvider(audioStorageService.getProviderType());
        asset.setBucketName(audioStorageService.getBucketName());
        asset.setObjectKey(reservation.getObjectKey());
        asset.setOriginalFileName(session.getFileName() != null ? session.getFileName() : "recording.webm");
        asset.setContentType(session.getMimeType() != null ? session.getMimeType() : "audio/webm");
        asset.setFileSizeBytes(verifiedObjectBytes);
        asset.setChecksumSha256(request.getChecksumSha256() != null && request.getChecksumSha256().length() == 64
                ? request.getChecksumSha256()
                : "0000000000000000000000000000000000000000000000000000000000000000");
        asset.setUploadedAt(now);
        asset.setDeletionStatus("ACTIVE");
        asset.setRetentionExpiresAt(retentionExpiresAt);
        audioAssetRepository.save(asset);

        if (session.getStoppedAt() == null) {
            session.setStoppedAt(now);
        }
        session.setStatus(RecordingStatus.UPLOADED);
        session.setFileSizeBytes(verifiedObjectBytes);
        recordingSessionRepository.save(session);

        meetingProcessingService.enqueueTranscriptionForUploadedRecording(
                session, currentUserId, asset.getChecksumSha256());

        return AudioUploadResponseDto.builder()
                .recordingSessionId(recordingId)
                .status(RecordingStatus.UPLOADED)
                .asset(AudioAssetResponseDto.fromEntity(asset))
                .message("Large audio file uploaded and verified successfully")
                .build();
    }

    @Transactional
    public void abortUpload(UUID recordingId, UUID uploadId, UUID currentUserId) {
        UploadReservation reservation = getAuthorizedReservation(recordingId, uploadId, currentUserId);
        if (reservation.getProviderUploadId() != null && !reservation.getProviderUploadId().isBlank()) {
            audioStorageService.abortMultipartUpload(reservation.getObjectKey(), reservation.getProviderUploadId());
        }
        storageQuotaService.releaseReservation(reservation.getId(), UploadReservationStatus.ABORTED);
        RecordingSession session = reservation.getRecordingSession();
        if (session.getStatus() == RecordingStatus.UPLOADING) {
            session.setStatus(RecordingStatus.STOPPED);
            recordingSessionRepository.save(session);
        }
    }

    @Transactional(readOnly = true)
    public UploadReservation getStatus(UUID recordingId, UUID uploadId, UUID currentUserId) {
        return getAuthorizedReservation(recordingId, uploadId, currentUserId);
    }

    private UploadReservation getAuthorizedReservation(UUID recordingId, UUID uploadId, UUID currentUserId) {
        UploadReservation reservation = reservationRepository.findByIdAndRecordingSessionId(uploadId, recordingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Upload session not found"));

        UUID orgId = reservation.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        boolean isElevated = member.getRole() == OrganizationRole.OWNER || member.getRole() == OrganizationRole.ADMIN;
        boolean isCreator = reservation.getRecordingSession().getCreatedBy().getId().equals(currentUserId)
                && member.getRole() != OrganizationRole.VIEWER;
        if (!isElevated && !isCreator) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied for upload session");
        }
        return reservation;
    }

    private String normalizeAndValidateMime(String contentType) {
        String base = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_MIME_TYPES.contains(base)) {
            throw new InvalidAudioFormatException("Unsupported audio format: " + base);
        }
        return base;
    }

    private String extractSafeExtension(String fileName, String mime) {
        String clean = sanitizeFileName(fileName);
        int dot = clean.lastIndexOf('.');
        if (dot > 0 && dot < clean.length() - 1) {
            return clean.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (mime.contains("mp4")) return "m4a";
        if (mime.contains("mpeg") || mime.contains("mp3")) return "mp3";
        if (mime.contains("wav")) return "wav";
        if (mime.contains("ogg")) return "ogg";
        return "webm";
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) return "recording.webm";
        return fileName.replaceAll("[/\\\\]+", "_").replace("..", "_").trim();
    }
}
