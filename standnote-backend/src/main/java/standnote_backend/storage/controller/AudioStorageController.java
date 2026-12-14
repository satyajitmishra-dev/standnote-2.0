package standnote_backend.storage.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import standnote_backend.storage.dto.AudioDownloadResponseDto;
import standnote_backend.storage.dto.AudioUploadResponseDto;
import standnote_backend.storage.service.AudioUploadService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/recordings/{recordingId}")
public class AudioStorageController {

    private final AudioUploadService audioUploadService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AudioUploadResponseDto> uploadAudio(
            @PathVariable UUID recordingId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        AudioUploadResponseDto response = audioUploadService.uploadAudio(recordingId, currentUserId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/audio/download")
    public ResponseEntity<AudioDownloadResponseDto> getAudioDownloadUrl(
            @PathVariable UUID recordingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        AudioDownloadResponseDto response = audioUploadService.getDownloadUrl(recordingId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/audio")
    public ResponseEntity<Void> deleteAudio(
            @PathVariable UUID recordingId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID currentUserId = UUID.fromString(jwt.getSubject());
        audioUploadService.deleteAudio(recordingId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}

