package standnote_backend.transcription.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import standnote_backend.transcription.config.TranscriptionProperties;
import standnote_backend.transcription.provider.RawSegmentDto;
import standnote_backend.transcription.provider.SpeechToTextProvider;
import standnote_backend.transcription.provider.TranscriptionOptions;
import standnote_backend.transcription.provider.TranscriptionResult;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

@Slf4j
@Service
public class AudioChunkingService {

    private static final int CHUNK_CONCURRENCY = 3;

    private final TranscriptionProperties properties;
    private final SpeechToTextProvider speechToTextProvider;
    private final Executor transcriptionTaskExecutor;

    public AudioChunkingService(
            TranscriptionProperties properties,
            SpeechToTextProvider speechToTextProvider,
            @Qualifier("transcriptionTaskExecutor") Executor transcriptionTaskExecutor
    ) {
        this.properties = properties;
        this.speechToTextProvider = speechToTextProvider;
        this.transcriptionTaskExecutor = transcriptionTaskExecutor;
    }

    private record AudioChunkPayload(int index, byte[] bytes, String fileName) {}

    /**
     * Transcribes audio, splitting into bounded parallel batches when file size exceeds the provider limit.
     * Preserves strict chronological order, aggregates transcript text, and offsets segment timestamps accurately.
     */
    public TranscriptionResult transcribeWithChunking(
            InputStream audioStream,
            long fileSize,
            String fileName,
            String contentType,
            TranscriptionOptions options) throws Exception {

        long maxChunkSize = properties.getChunkSizeBytes();
        if ("GEMINI".equalsIgnoreCase(speechToTextProvider.getProviderName())) {
            maxChunkSize = Math.max(maxChunkSize, 100L * 1024 * 1024);
        }

        if (fileSize > 0 && fileSize <= maxChunkSize) {
            log.info("Audio size ({} bytes) is within provider single-request limit ({} bytes). Sending directly.",
                    fileSize, maxChunkSize);
            return speechToTextProvider.transcribeAudio(audioStream, fileName, contentType, options);
        }

        log.info("Audio size ({} bytes) exceeds provider limit ({} bytes). Processing in bounded parallel chunk batches.",
                fileSize, maxChunkSize);

        List<RawSegmentDto> allSegments = new ArrayList<>();
        StringBuilder fullTranscript = new StringBuilder();
        double timeOffsetSeconds = 0.0;
        int chunkIndex = 0;
        int segmentSequence = 0;

        byte[] readBuffer = new byte[(int) maxChunkSize];
        List<AudioChunkPayload> pendingBatch = new ArrayList<>(CHUNK_CONCURRENCY);

        int bytesRead;
        while ((bytesRead = readFullyUpTo(audioStream, readBuffer)) > 0) {
            chunkIndex++;
            byte[] slice = Arrays.copyOf(readBuffer, bytesRead);
            String chunkFileName = String.format("chunk_%d_%s", chunkIndex, fileName != null ? fileName : "audio.webm");
            pendingBatch.add(new AudioChunkPayload(chunkIndex, slice, chunkFileName));

            if (pendingBatch.size() >= CHUNK_CONCURRENCY) {
                timeOffsetSeconds = transcribeAndAppendBatch(
                        pendingBatch, contentType, options, fullTranscript, allSegments, timeOffsetSeconds, segmentSequence
                );
                segmentSequence = allSegments.size();
                pendingBatch.clear();
            }
        }

        if (!pendingBatch.isEmpty()) {
            timeOffsetSeconds = transcribeAndAppendBatch(
                    pendingBatch, contentType, options, fullTranscript, allSegments, timeOffsetSeconds, segmentSequence
            );
            pendingBatch.clear();
        }

        return TranscriptionResult.builder()
                .text(fullTranscript.toString())
                .language(options != null && options.getLanguage() != null ? options.getLanguage() : "en")
                .durationSeconds((long) Math.ceil(timeOffsetSeconds))
                .segments(allSegments)
                .build();
    }

    private double transcribeAndAppendBatch(
            List<AudioChunkPayload> batch,
            String contentType,
            TranscriptionOptions options,
            StringBuilder fullTranscript,
            List<RawSegmentDto> allSegments,
            double timeOffsetSeconds,
            int segmentSequence
    ) throws Exception {
        List<CompletableFuture<TranscriptionResult>> futures = batch.stream()
                .map(chunk -> CompletableFuture.supplyAsync(() -> {
                    log.info("Transcribing audio chunk {}: {} bytes", chunk.index(), chunk.bytes().length);
                    return speechToTextProvider.transcribeAudio(
                            new ByteArrayInputStream(chunk.bytes()),
                            chunk.fileName(),
                            contentType,
                            options
                    );
                }, transcriptionTaskExecutor))
                .toList();

        List<TranscriptionResult> results = new ArrayList<>(futures.size());
        try {
            for (CompletableFuture<TranscriptionResult> future : futures) {
                results.add(future.join());
            }
        } catch (CompletionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw ex;
        }

        for (TranscriptionResult chunkResult : results) {
            if (chunkResult == null) continue;

            if (chunkResult.getText() != null && !chunkResult.getText().isBlank()) {
                if (!fullTranscript.isEmpty()) {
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

        return timeOffsetSeconds;
    }

    public String getProviderName() {
        return speechToTextProvider.getProviderName();
    }

    public String getModelName() {
        return speechToTextProvider.getModelName();
    }

    private static int readFullyUpTo(InputStream stream, byte[] buffer) throws Exception {
        int totalRead = 0;
        while (totalRead < buffer.length) {
            int n = stream.read(buffer, totalRead, buffer.length - totalRead);
            if (n < 0) {
                break;
            }
            totalRead += n;
        }
        return totalRead;
    }
}
