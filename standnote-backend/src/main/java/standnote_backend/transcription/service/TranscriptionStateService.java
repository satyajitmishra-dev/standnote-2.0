package standnote_backend.transcription.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.transcription.entity.TranscriptSegment;
import standnote_backend.transcription.entity.Transcription;
import standnote_backend.transcription.enums.TranscriptionStatus;
import standnote_backend.transcription.provider.RawSegmentDto;
import standnote_backend.transcription.provider.TranscriptionResult;
import standnote_backend.transcription.repository.TranscriptSegmentRepository;
import standnote_backend.transcription.repository.TranscriptionRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TranscriptionStateService {

    private final TranscriptionRepository transcriptionRepository;
    private final TranscriptSegmentRepository transcriptSegmentRepository;

    @Transactional
    public Transcription markProcessing(UUID transcriptionId) {
        Transcription transcription = transcriptionRepository.findById(transcriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Transcription not found: " + transcriptionId));

        transcription.setStatus(TranscriptionStatus.PROCESSING);
        transcription.setStartedAt(Instant.now());
        transcription.setErrorCode(null);
        transcription.setErrorMessage(null);
        return transcriptionRepository.save(transcription);
    }

    @Transactional
    public void saveCompletedTranscription(UUID transcriptionId, TranscriptionResult result) {
        Transcription transcription = transcriptionRepository.findById(transcriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Transcription not found: " + transcriptionId));

        if (result != null && result.getSegments() != null && !result.getSegments().isEmpty()) {
            List<TranscriptSegment> entities = new ArrayList<>();
            int seq = 1;
            for (RawSegmentDto rawSeg : result.getSegments()) {
                TranscriptSegment segment = TranscriptSegment.builder()
                        .transcription(transcription)
                        .sequenceNumber(seq++)
                        .startTimeSeconds(rawSeg.getStart() != null ? rawSeg.getStart() : 0.0)
                        .endTimeSeconds(rawSeg.getEnd() != null ? rawSeg.getEnd() : 0.0)
                        .text(rawSeg.getText() != null ? rawSeg.getText().trim() : "")
                        .build();
                entities.add(segment);
            }
            transcriptSegmentRepository.saveAll(entities);
            log.info("Persisted {} transcript segments for transcription={}", entities.size(), transcriptionId);
        }

        transcription.setStatus(TranscriptionStatus.COMPLETED);
        if (result != null) {
            transcription.setTranscriptText(result.getText());
            if (result.getLanguage() != null && !result.getLanguage().isBlank()) {
                transcription.setLanguage(result.getLanguage());
            }
            if (result.getDurationSeconds() != null) {
                transcription.setDurationSeconds(result.getDurationSeconds());
            }
        }
        transcription.setCompletedAt(Instant.now());
        transcriptionRepository.save(transcription);
        log.info("Transcription {} marked as COMPLETED", transcriptionId);
    }

    @Transactional
    public void markFailed(UUID transcriptionId, String errorCode, String errorMessage) {
        transcriptionRepository.findById(transcriptionId).ifPresent(transcription -> {
            transcription.setStatus(TranscriptionStatus.FAILED);
            transcription.setErrorCode(errorCode != null ? errorCode : "TRANSCRIPTION_ERROR");
            if (errorMessage != null) {
                transcription.setErrorMessage(errorMessage.length() > 950 ? errorMessage.substring(0, 950) : errorMessage);
            } else {
                transcription.setErrorMessage("Unknown transcription error occurred");
            }
            transcription.setCompletedAt(Instant.now());
            transcriptionRepository.save(transcription);
            log.warn("Transcription {} marked as FAILED with code={}: {}", transcriptionId, errorCode, errorMessage);
        });
    }

    @Transactional
    public Transcription resetForRetry(UUID transcriptionId) {
        Transcription transcription = transcriptionRepository.findById(transcriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Transcription not found: " + transcriptionId));

        transcriptSegmentRepository.deleteByTranscriptionId(transcriptionId);
        transcription.setStatus(TranscriptionStatus.PENDING);
        transcription.setErrorCode(null);
        transcription.setErrorMessage(null);
        transcription.setStartedAt(null);
        transcription.setCompletedAt(null);
        transcription.setTranscriptText(null);
        transcription.setDurationSeconds(null);
        return transcriptionRepository.save(transcription);
    }
}
