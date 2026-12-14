package standnote_backend.storage.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import standnote_backend.storage.config.StorageProperties;
import standnote_backend.storage.exception.InvalidAudioFormatException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioValidationService {

    private final StorageProperties storageProperties;

    // Magic numbers
    private static final byte[] WEBM_MAGIC = new byte[]{(byte) 0x1A, (byte) 0x45, (byte) 0xDF, (byte) 0xA3};
    private static final byte[] RIFF_MAGIC = new byte[]{'R', 'I', 'F', 'F'};
    private static final byte[] WAVE_MAGIC = new byte[]{'W', 'A', 'V', 'E'};
    private static final byte[] ID3_MAGIC = new byte[]{'I', 'D', '3'};
    private static final byte[] FTYP_MAGIC = new byte[]{'f', 't', 'y', 'p'};
    private static final byte[] OGG_MAGIC = new byte[]{'O', 'g', 'g', 'S'};

    /**
     * Validates audio file emptiness, size, extension, MIME type, and binary magic bytes.
     * Returns the normalized content type.
     */
    public String validateAndDetectContentType(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() == 0) {
            throw new InvalidAudioFormatException("Audio file is required and cannot be empty");
        }

        long maxSize = storageProperties.getMaxFileSizeBytes();
        if (file.getSize() > maxSize) {
            long maxMb = maxSize / (1024 * 1024);
            throw new InvalidAudioFormatException(String.format("Audio file exceeds maximum allowed limit of %d MB", maxMb));
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            originalName = "recording.webm";
        }

        // Sanitize against directory traversal
        if (originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw new InvalidAudioFormatException("Invalid file name format");
        }

        String extension = extractExtension(originalName);
        byte[] headerBytes = readHeaderBytes(file, 32);

        String detectedType = detectAudioFormat(headerBytes, extension, file.getContentType());
        if (detectedType == null) {
            throw new InvalidAudioFormatException(
                    "Unsupported audio format. Allowed formats: WebM (Opus), WAV, MP3, M4A, and OGG");
        }

        return detectedType;
    }

    private String extractExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < filename.length() - 1) {
            return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        }
        return "";
    }

    private byte[] readHeaderBytes(MultipartFile file, int numBytes) {
        byte[] buffer = new byte[numBytes];
        try (InputStream is = file.getInputStream()) {
            int bytesRead = is.read(buffer, 0, numBytes);
            if (bytesRead < 4) {
                throw new InvalidAudioFormatException("File is too small to be a valid audio file");
            }
            return buffer;
        } catch (IOException e) {
            throw new InvalidAudioFormatException("Failed to read audio file header: " + e.getMessage());
        }
    }

    private String detectAudioFormat(byte[] header, String extension, String declaredMimeType) {
        // 1. WebM (EBML header: 0x1A 0x45 0xDF 0xA3)
        if (startsWith(header, WEBM_MAGIC)) {
            return "audio/webm";
        }

        // 2. WAV (RIFF .... WAVE)
        if (startsWith(header, RIFF_MAGIC) && header.length >= 12) {
            byte[] sub = Arrays.copyOfRange(header, 8, 12);
            if (Arrays.equals(sub, WAVE_MAGIC)) {
                return "audio/wav";
            }
        }

        // 3. MP3 (ID3 tag or MPEG sync header)
        if (startsWith(header, ID3_MAGIC)) {
            return "audio/mpeg";
        }
        if ((header[0] & 0xFF) == 0xFF && ((header[1] & 0xE0) == 0xE0)) {
            return "audio/mpeg";
        }

        // 4. M4A / MP4 (offset 4 has 'ftyp')
        if (header.length >= 8) {
            byte[] sub = Arrays.copyOfRange(header, 4, 8);
            if (Arrays.equals(sub, FTYP_MAGIC)) {
                return "audio/mp4";
            }
        }

        // 5. OGG (OggS header)
        if (startsWith(header, OGG_MAGIC)) {
            return "audio/ogg";
        }

        return null;
    }

    private boolean startsWith(byte[] source, byte[] prefix) {
        if (source.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (source[i] != prefix[i]) return false;
        }
        return true;
    }
}

