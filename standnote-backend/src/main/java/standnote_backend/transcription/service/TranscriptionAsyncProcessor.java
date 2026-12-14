package standnote_backend.transcription.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import standnote_backend.storage.entity.AudioAsset;
import standnote_backend.storage.repository.AudioAssetRepository;
import standnote_backend.storage.service.AudioStorageService;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.exception.TranscriptionException;
import standnote_backend.transcription.provider.TranscriptionOptions;
import standnote_backend.transcription.provider.TranscriptionResult;
import standnote_backend.transcription.repository.TranscriptionRepository;

import java.io.InputStream;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TranscriptionAsyncProcessor {

    private final TranscriptionRepository transcriptionRepository;
    private final AudioAssetRepository audioAssetRepository;
    private final AudioStorageService audioStorageService;
    private final AudioChunkingService audioChunkingService;
    private final TranscriptionStateService stateService;

    @Async("transcriptionTaskExecutor")
    public void processTranscriptionAsync(UUID transcriptionId, String prompt) {
        log.info("Starting asynchronous transcription processing for transcriptionId={}", transcriptionId);

        try {
            stateService.markProcessing(transcriptionId);

            Transcription transcription = transcriptionRepository.findById(transcriptionId)
                    .orElseThrow(() -> new TranscriptionException("TRANSCRIPTION_NOT_FOUND", "Transcription not found: " + transcriptionId));

            UUID recordingId = transcription.getRecordingSession().getId();
            AudioAsset audioAsset = audioAssetRepository.findByRecordingSessionId(recordingId)
                    .orElseThrow(() -> new TranscriptionException("AUDIO_ASSET_NOT_FOUND", "Audio asset not found for recording session: " + recordingId));

            TranscriptionOptions options = TranscriptionOptions.builder()
                    .language(transcription.getLanguage())
                    .prompt(prompt)
                    .build();

            log.info("Streaming audio key={} ({} bytes) for transcriptionId={}",
                    audioAsset.getObjectKey(), audioAsset.getFileSizeBytes(), transcriptionId);

            try (InputStream audioStream = audioStorageService.getAudioStream(audioAsset.getObjectKey())) {
                TranscriptionResult result = audioChunkingService.transcribeWithChunking(
                        audioStream,
                        audioAsset.getFileSizeBytes(),
                        audioAsset.getOriginalFileName(),
                        audioAsset.getContentType(),
                        options
                );

                stateService.saveCompletedTranscription(transcriptionId, result);
                log.info("Completed transcription processing for transcriptionId={}", transcriptionId);
            }
        } catch (TranscriptionException ex) {
            log.error("Transcription domain failure for transcriptionId={}: code={}, message={}",
                    transcriptionId, ex.getErrorCode(), ex.getMessage());
            stateService.markFailed(transcriptionId, ex.getErrorCode(), ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected transcription processing failure for transcriptionId={}: {}",
                    transcriptionId, ex.getMessage(), ex);
            stateService.markFailed(transcriptionId, "INTERNAL_PROCESSING_ERROR", ex.getMessage());
        }
    }
}

