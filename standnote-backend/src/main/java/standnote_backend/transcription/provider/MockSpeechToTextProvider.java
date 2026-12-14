package standnote_backend.transcription.provider;

import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class MockSpeechToTextProvider implements SpeechToTextProvider {

    public MockSpeechToTextProvider() {
        log.info("Initialized Mock/Local Speech-to-Text Provider (Fallback for local development and verification)");
    }

    @Override
    public TranscriptionResult transcribeAudio(
            InputStream audioStream,
            String fileName,
            String contentType,
            TranscriptionOptions options) {

        log.info("Mock transcription processing audio file: fileName={}, contentType={}", fileName, contentType);

        List<RawSegmentDto> segments = new ArrayList<>();
        segments.add(RawSegmentDto.builder()
                .id(0)
                .start(0.0)
                .end(4.5)
                .text("Welcome everyone to today's StandNote engineering sync.")
                .build());
        segments.add(RawSegmentDto.builder()
                .id(1)
                .start(4.5)
                .end(9.2)
                .text("Let's review the speech-to-text pipeline and multi-tenant audio processing architecture.")
                .build());
        segments.add(RawSegmentDto.builder()
                .id(2)
                .start(9.2)
                .end(15.0)
                .text("The object storage integration with Cloudflare R2 is working smoothly and ready for transcription.")
                .build());

        String fullText = "Welcome everyone to today's StandNote engineering sync. " +
                "Let's review the speech-to-text pipeline and multi-tenant audio processing architecture. " +
                "The object storage integration with Cloudflare R2 is working smoothly and ready for transcription.";

        return TranscriptionResult.builder()
                .text(fullText)
                .language(options != null && options.getLanguage() != null ? options.getLanguage() : "en")
                .durationSeconds(15L)
                .segments(segments)
                .build();
    }

    @Override
    public String getProviderName() {
        return "MOCK_WHISPER";
    }

    @Override
    public boolean isConfigured() {
        return true;
    }
}

