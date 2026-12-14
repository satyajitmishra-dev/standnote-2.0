package standnote_backend.transcription.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Extracts and compresses speech audio (16kHz mono MP3) via FFmpeg when available.
 * Dramatically shrinks video (.mp4/.webm) and uncompressed (.wav) files before Whisper upload,
 * falling back seamlessly to the raw stream if FFmpeg is absent or fails.
 */
@Slf4j
@Service
public class AudioPreprocessingService {

    private static final long COMPRESSION_SIZE_THRESHOLD_BYTES = 12L * 1024 * 1024;
    private static final int FFMPEG_TIMEOUT_SECONDS = 120;

    private volatile Boolean ffmpegAvailable;

    public record PreparedAudio(
            InputStream stream,
            long fileSizeBytes,
            String fileName,
            String contentType,
            Path tempDirectory
    ) implements AutoCloseable {
        @Override
        public void close() {
            try {
                if (stream != null) {
                    stream.close();
                }
            } catch (IOException ignored) {
                // Best-effort stream close
            }
            if (tempDirectory != null) {
                try (var walk = Files.walk(tempDirectory)) {
                    walk.sorted(Comparator.reverseOrder())
                            .forEach(path -> {
                                try {
                                    Files.deleteIfExists(path);
                                } catch (IOException ignored) {
                                    // Best-effort cleanup
                                }
                            });
                } catch (IOException ignored) {
                    // Best-effort cleanup
                }
            }
        }
    }

    public PreparedAudio prepareForTranscription(
            InputStream sourceStream,
            long fileSizeBytes,
            String fileName,
            String contentType
    ) {
        if (!shouldAttemptTranscode(fileSizeBytes, fileName, contentType) || !isFfmpegAvailable()) {
            return new PreparedAudio(sourceStream, fileSizeBytes, fileName, contentType, null);
        }

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("standnote-tx-");
            String ext = extractExtension(fileName);
            Path inputFile = tempDir.resolve("input" + ext);
            Path outputFile = tempDir.resolve("speech.mp3");

            Files.copy(sourceStream, inputFile, StandardCopyOption.REPLACE_EXISTING);
            long copiedBytes = Files.size(inputFile);

            ProcessBuilder pb = new ProcessBuilder(
                    "ffmpeg",
                    "-y",
                    "-nostdin",
                    "-loglevel", "error",
                    "-i", inputFile.toAbsolutePath().toString(),
                    "-vn",
                    "-ac", "1",
                    "-ar", "16000",
                    "-b:a", "32k",
                    "-f", "mp3",
                    outputFile.toAbsolutePath().toString()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();

            String ffmpegError = new String(process.getInputStream().readAllBytes());
            boolean finished = process.waitFor(FFMPEG_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("FFmpeg audio extraction timed out after {}s for {}; using original audio",
                        FFMPEG_TIMEOUT_SECONDS, fileName);
                return new PreparedAudio(Files.newInputStream(inputFile), copiedBytes, fileName, contentType, tempDir);
            }

            if (process.exitValue() == 0 && Files.exists(outputFile)) {
                long outputBytes = Files.size(outputFile);
                if (outputBytes > 0 && (isVideoMedia(fileName, contentType) || outputBytes < copiedBytes)) {
                    Files.deleteIfExists(inputFile);
                    log.info("FFmpeg preprocessed {} ({} bytes -> {} bytes MP3 speech)",
                            fileName, copiedBytes, outputBytes);
                    return new PreparedAudio(
                            Files.newInputStream(outputFile),
                            outputBytes,
                            "speech.mp3",
                            "audio/mpeg",
                            tempDir
                    );
                }
            } else {
                log.warn("FFmpeg preprocessing skipped (exit={}) for {}: {}",
                        process.exitValue(), fileName, ffmpegError.trim());
            }

            return new PreparedAudio(Files.newInputStream(inputFile), copiedBytes, fileName, contentType, tempDir);
        } catch (Exception ex) {
            log.warn("FFmpeg preprocessing failed for {}: {}. Falling back safely.", fileName, ex.getMessage());
            PreparedAudio fallback = new PreparedAudio(null, 0, fileName, contentType, tempDir);
            fallback.close();
            return new PreparedAudio(sourceStream, fileSizeBytes, fileName, contentType, null);
        }
    }

    private boolean isFfmpegAvailable() {
        Boolean cached = ffmpegAvailable;
        if (cached != null) {
            return cached;
        }
        try {
            Process p = new ProcessBuilder("ffmpeg", "-version")
                    .redirectErrorStream(true)
                    .start();
            p.getInputStream().readAllBytes();
            boolean ok = p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0;
            ffmpegAvailable = ok;
            log.info("FFmpeg speech preprocessing availability: {}", ok);
            return ok;
        } catch (Exception ex) {
            ffmpegAvailable = false;
            log.info("FFmpeg not found on PATH; speech preprocessing disabled (using direct upload streams)");
            return false;
        }
    }

    private static boolean shouldAttemptTranscode(long fileSizeBytes, String fileName, String contentType) {
        return isVideoMedia(fileName, contentType) || fileSizeBytes > COMPRESSION_SIZE_THRESHOLD_BYTES;
    }

    private static boolean isVideoMedia(String fileName, String contentType) {
        String lowerType = contentType != null ? contentType.toLowerCase(Locale.ROOT) : "";
        String lowerName = fileName != null ? fileName.toLowerCase(Locale.ROOT) : "";
        return lowerType.startsWith("video/")
                || lowerName.endsWith(".mp4")
                || lowerName.endsWith(".mkv")
                || lowerName.endsWith(".mov");
    }

    private static String extractExtension(String fileName) {
        if (fileName == null) return ".audio";
        int idx = fileName.lastIndexOf('.');
        if (idx >= 0 && idx < fileName.length() - 1) {
            String ext = fileName.substring(idx).replaceAll("[^a-zA-Z0-9.]", "");
            if (!ext.isBlank()) return ext;
        }
        return ".audio";
    }
}
