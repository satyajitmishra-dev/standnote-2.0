package standnote_backend.summary.provider;

public interface MeetingIntelligenceProvider {

    IntelligenceGenerationResult generateSummary(String prompt, String systemInstruction, String language) throws Exception;

    String getProviderName();

    String getModelName();
}

