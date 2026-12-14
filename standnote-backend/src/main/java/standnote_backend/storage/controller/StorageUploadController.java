package standnote_backend.storage.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.billing.dto.StorageUsageResponseDto;
import standnote_backend.billing.entity.UploadReservation;
import standnote_backend.billing.service.SubscriptionService;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.UserRepository;
import standnote_backend.storage.dto.AudioUploadResponseDto;
import standnote_backend.storage.dto.CompleteMultipartUploadRequestDto;
import standnote_backend.storage.dto.InitiateMultipartUploadRequestDto;
import standnote_backend.storage.dto.InitiateMultipartUploadResponseDto;
import standnote_backend.storage.service.MultipartUploadService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class StorageUploadController {

    private final MultipartUploadService multipartUploadService;
    private final SubscriptionService subscriptionService;
    private final UserRepository userRepository;

    @PostMapping("/recordings/{recordingId}/uploads/initiate")
    public ResponseEntity<InitiateMultipartUploadResponseDto> initiateMultipartUpload(
            @PathVariable UUID recordingId,
            @Valid @RequestBody InitiateMultipartUploadRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(multipartUploadService.initiateUpload(recordingId, currentUserId, request));
    }

    @PostMapping("/recordings/{recordingId}/uploads/{uploadId}/parts")
    public ResponseEntity<List<InitiateMultipartUploadResponseDto.PresignedPartDto>> refreshParts(
            @PathVariable UUID recordingId,
            @PathVariable UUID uploadId,
            @RequestBody Map<String, List<Integer>> body,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        List<Integer> partNumbers = body.getOrDefault("partNumbers", List.of());
        return ResponseEntity.ok(
                multipartUploadService.refreshPartUrls(recordingId, uploadId, currentUserId, partNumbers));
    }

    @PostMapping("/recordings/{recordingId}/uploads/{uploadId}/complete")
    public ResponseEntity<AudioUploadResponseDto> completeMultipartUpload(
            @PathVariable UUID recordingId,
            @PathVariable UUID uploadId,
            @Valid @RequestBody CompleteMultipartUploadRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(
                multipartUploadService.completeUpload(recordingId, uploadId, currentUserId, request));
    }

    @PostMapping("/recordings/{recordingId}/uploads/{uploadId}/abort")
    public ResponseEntity<Void> abortMultipartUpload(
            @PathVariable UUID recordingId,
            @PathVariable UUID uploadId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        multipartUploadService.abortUpload(recordingId, uploadId, currentUserId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/recordings/{recordingId}/uploads/{uploadId}")
    public ResponseEntity<Map<String, Object>> getUploadStatus(
            @PathVariable UUID recordingId,
            @PathVariable UUID uploadId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        UploadReservation res = multipartUploadService.getStatus(recordingId, uploadId, currentUserId);
        return ResponseEntity.ok(Map.of(
                "uploadId", res.getId(),
                "status", res.getStatus().name(),
                "requestedBytes", res.getRequestedBytes(),
                "confirmedBytes", res.getConfirmedBytes() != null ? res.getConfirmedBytes() : 0L,
                "expiresAt", res.getExpiresAt()
        ));
    }

    @GetMapping("/storage/usage")
    public ResponseEntity<StorageUsageResponseDto> getStorageUsage(@AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return ResponseEntity.ok(subscriptionService.getStorageAndUsageResponse(user));
    }
}
