package standnote_backend.transcription.provider;

import java.io.InputStream;

public interface SpeechToTextProvider {

    TranscriptionResult transcribeAudio(
            InputStream audioStream,
            String fileName,
            String contentType,
            TranscriptionOptions options);

    String getProviderName();

    boolean isConfigured();
}

