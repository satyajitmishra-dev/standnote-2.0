package standnote_backend.transcription.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import standnote_backend.transcription.config.TranscriptionProperties;
import standnote_backend.transcription.provider.RawSegmentDto;
import standnote_backend.transcription.provider.SpeechToTextProvider;
import standnote_backend.transcription.provider.TranscriptionOptions;
import standnote_backend.transcription.provider.TranscriptionResult;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioChunkingService {

    private final TranscriptionProperties properties;
    private final SpeechToTextProvider speechToTextProvider;

    /**
     * Transcribes audio, splitting into sequential chunks if file size exceeds provider limit.
     * Preserves chronological order, aggregates transcript text, and offsets segment timestamps accurately.
     */
    public TranscriptionResult transcribeWithChunking(
            InputStream audioStream,
            long fileSize,
            String fileName,
            String contentType,
            TranscriptionOptions options) throws Exception {

        long maxChunkSize = properties.getChunkSizeBytes();

        if (fileSize <= maxChunkSize) {
            log.info("Audio size ({} bytes) is within provider single-request limit ({} bytes). Sending directly.",
                    fileSize, maxChunkSize);
            return speechToTextProvider.transcribeAudio(audioStream, fileName, contentType, options);
        }

        log.info("Audio size ({} bytes) exceeds provider limit ({} bytes). Processing in sequential chunks.",
                fileSize, maxChunkSize);

        List<RawSegmentDto> allSegments = new ArrayList<>();
        StringBuilder fullTranscript = new StringBuilder();
        double timeOffsetSeconds = 0.0;
        int chunkIndex = 0;
        int segmentSequence = 0;

        byte[] buffer = new byte[(int) maxChunkSize];
        int bytesRead;

        while ((bytesRead = audioStream.read(buffer)) > 0) {
            chunkIndex++;
            log.info("Transcribing audio chunk {}: {} bytes", chunkIndex, bytesRead);

            ByteArrayInputStream chunkStream = new ByteArrayInputStream(buffer, 0, bytesRead);
            String chunkFileName = String.format("chunk_%d_%s", chunkIndex, fileName != null ? fileName : "audio.webm");

            TranscriptionResult chunkResult = speechToTextProvider.transcribeAudio(
                    chunkStream, chunkFileName, contentType, options);

            if (chunkResult != null) {
                if (chunkResult.getText() != null && !chunkResult.getText().isBlank()) {
                    if (fullTranscript.length() > 0) {
                        fullTranscript.append(" ");
                    }
                    fullTranscript.append(chunkResult.getText().trim());
                }

                if (chunkResult.getSegments() != null) {
                    for (RawSegmentDto rawSeg : chunkResult.getSegments()) {
                        double adjustedStart = (rawSeg.getStart() != null ? rawSeg.getStart() : 0.0) + timeOffsetSeconds;
                        double adjustedEnd = (rawSeg.getEnd() != null ? rawSeg.getEnd() : 0.0) + timeOffsetSeconds;

                        allSegments.add(RawSegmentDto.builder()
                                .id(segmentSequence++)
                                .start(adjustedStart)
                                .end(adjustedEnd)
                                .text(rawSeg.getText())
                                .build());
                    }
                }

                double chunkDuration = (chunkResult.getDurationSeconds() != null && chunkResult.getDurationSeconds() > 0)
                        ? chunkResult.getDurationSeconds()
                        : (chunkResult.getSegments() != null && !chunkResult.getSegments().isEmpty())
                        ? chunkResult.getSegments().get(chunkResult.getSegments().size() - 1).getEnd()
                        : 0.0;

                timeOffsetSeconds += chunkDuration;
            }
        }

        return TranscriptionResult.builder()
                .text(fullTranscript.toString())
                .language(options != null && options.getLanguage() != null ? options.getLanguage() : "en")
                .durationSeconds((long) Math.ceil(timeOffsetSeconds))
                .segments(allSegments)
                .build();
    }
}

