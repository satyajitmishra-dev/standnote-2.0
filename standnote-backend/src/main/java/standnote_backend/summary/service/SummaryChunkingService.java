package standnote_backend.summary.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import standnote_backend.summary.config.SummaryProperties;
import standnote_backend.summary.prompt.SummaryPromptBuilder;
import standnote_backend.summary.provider.IntelligenceGenerationResult;
import standnote_backend.summary.provider.MeetingIntelligenceProvider;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SummaryChunkingService {

    private final SummaryProperties properties;
    private final MeetingIntelligenceProvider intelligenceProvider;
    private final SummaryPromptBuilder promptBuilder;

    /**
     * Processes transcript into structured meeting intelligence.
     * Evaluates transcript size and executes either direct generation or hierarchical chunked summarization
     * to safely accommodate long meetings without context truncation or loss of critical decisions.
     */
    public IntelligenceGenerationResult processTranscript(
            String meetingTitle,
            String transcriptText,
            String language,
            String customization) throws Exception {

        if (transcriptText == null || transcriptText.isBlank()) {
            throw new IllegalArgumentException("Transcript text must not be empty");
        }

        int maxChunkTokens = properties.getMaxChunkTokens();
        // Approximate 1 token ~= 4 characters in standard text
        int estimatedTokens = transcriptText.length() / 4;

        if (estimatedTokens <= maxChunkTokens) {
            log.info("Transcript size (~{} tokens) is within single-prompt context threshold ({} tokens). Generating directly.",
                    estimatedTokens, maxChunkTokens);

            String systemInstruction = promptBuilder.buildSystemInstruction(language);
            String userPrompt = promptBuilder.buildUserPrompt(meetingTitle, transcriptText, language, customization);

            return intelligenceProvider.generateSummary(userPrompt, systemInstruction, language);
        }

        log.info("Transcript size (~{} tokens) exceeds threshold ({} tokens). Executing hierarchical chunk summarization.",
                estimatedTokens, maxChunkTokens);

        int maxChunkChars = maxChunkTokens * 4;
        List<String> chunks = splitTextIntoLogicalChunks(transcriptText, maxChunkChars);
        log.info("Divided transcript into {} logical chunks for sequential analysis", chunks.size());

        List<String> intermediateSummaries = new ArrayList<>();
        String systemInstruction = promptBuilder.buildSystemInstruction(language);

        for (int i = 0; i < chunks.size(); i++) {
            String chunk = chunks.get(i);
            int partNum = i + 1;
            log.info("Processing transcript chunk {}/{} ({} chars)", partNum, chunks.size(), chunk.length());

            String chunkPrompt = promptBuilder.buildChunkPrompt(chunk, partNum, chunks.size(), language);
            IntelligenceGenerationResult chunkResult = intelligenceProvider.generateSummary(chunkPrompt, systemInstruction, language);

            if (chunkResult != null) {
                String intermediateText = (chunkResult.getSummaryText() != null && !chunkResult.getSummaryText().isBlank())
                        ? chunkResult.getSummaryText()
                        : chunkResult.getExecutiveSummary();
                if (intermediateText != null && !intermediateText.isBlank()) {
                    intermediateSummaries.add(intermediateText);
                }
            }
        }

        log.info("Consolidating {} intermediate chunk analyses into final meeting intelligence note", intermediateSummaries.size());
        String consolidationPrompt = promptBuilder.buildConsolidationPrompt(intermediateSummaries, meetingTitle, language);

        return intelligenceProvider.generateSummary(consolidationPrompt, systemInstruction, language);
    }

    /**
     * Splits long text at paragraph or newline boundaries to maintain complete sentences and conversational context.
     */
    private List<String> splitTextIntoLogicalChunks(String text, int maxChunkChars) {
        List<String> chunks = new ArrayList<>();
        int start = 0;
        int length = text.length();

        while (start < length) {
            int end = Math.min(start + maxChunkChars, length);

            // If not at the very end of text, seek a natural paragraph or sentence break backwards
            if (end < length) {
                int naturalBreak = text.lastIndexOf("\n\n", end);
                if (naturalBreak > start + (maxChunkChars / 2)) {
                    end = naturalBreak + 2;
                } else {
                    int newlineBreak = text.lastIndexOf("\n", end);
                    if (newlineBreak > start + (maxChunkChars / 2)) {
                        end = newlineBreak + 1;
                    } else {
                        int periodBreak = text.lastIndexOf(". ", end);
                        if (periodBreak > start + (maxChunkChars / 2)) {
                            end = periodBreak + 2;
                        }
                    }
                }
            }

            String chunk = text.substring(start, end).trim();
            if (!chunk.isBlank()) {
                chunks.add(chunk);
            }
            start = end;
        }

        return chunks;
    }
}

