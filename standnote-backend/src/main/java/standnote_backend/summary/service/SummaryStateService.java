package standnote_backend.summary.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.summary.entity.MeetingSummary;
import standnote_backend.summary.enums.SummaryStatus;
import standnote_backend.summary.provider.IntelligenceGenerationResult;
import standnote_backend.summary.repository.MeetingSummaryRepository;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SummaryStateService {

    private final MeetingSummaryRepository summaryRepository;

    @Transactional
    public MeetingSummary markProcessing(UUID summaryId) {
        MeetingSummary summary = summaryRepository.findById(summaryId)
                .orElseThrow(() -> new IllegalArgumentException("Summary not found: " + summaryId));

        summary.setStatus(SummaryStatus.PROCESSING);
        summary.setErrorCode(null);
        summary.setErrorMessage(null);
        return summaryRepository.save(summary);
    }

    @Transactional
    public void saveCompletedSummary(UUID summaryId, UUID meetingId, IntelligenceGenerationResult result) {
        // Mark previous summaries for this meeting as non-current
        summaryRepository.markAllAsNonCurrentForMeeting(meetingId);

        MeetingSummary summary = summaryRepository.findById(summaryId)
                .orElseThrow(() -> new IllegalArgumentException("Summary not found: " + summaryId));

        summary.setStatus(SummaryStatus.COMPLETED);
        summary.setIsCurrent(true);

        if (result != null) {
            summary.setExecutiveSummary(result.getExecutiveSummary());
            summary.setSummaryText(result.getSummaryText());
            summary.setStructuredContent(result.getStructuredContent());
            if (result.getProvider() != null) summary.setProvider(result.getProvider());
            if (result.getModelName() != null) summary.setModelName(result.getModelName());
            if (result.getPromptVersion() != null) summary.setPromptVersion(result.getPromptVersion());
            summary.setGeneratedAt(result.getGeneratedAt());
        }

        summaryRepository.save(summary);
        log.info("Persisted completed structured meeting summary id={} (version={}) for meetingId={}",
                summaryId, summary.getVersion(), meetingId);
    }

    @Transactional
    public void markFailed(UUID summaryId, String errorCode, String errorMessage) {
        summaryRepository.findById(summaryId).ifPresent(summary -> {
            summary.setStatus(SummaryStatus.FAILED);
            summary.setErrorCode(errorCode != null ? errorCode : "SUMMARY_GENERATION_FAILED");
            if (errorMessage != null) {
                summary.setErrorMessage(errorMessage.length() > 950 ? errorMessage.substring(0, 950) : errorMessage);
            } else {
                summary.setErrorMessage("Unknown failure during summary generation");
            }
            summaryRepository.save(summary);
            log.warn("Meeting summary {} marked as FAILED with code={}: {}", summaryId, errorCode, errorMessage);
        });
    }

    @Transactional
    public void deleteSummary(UUID summaryId, UUID meetingId) {
        MeetingSummary summary = summaryRepository.findById(summaryId)
                .orElseThrow(() -> new IllegalArgumentException("Summary not found: " + summaryId));

        boolean wasCurrent = Boolean.TRUE.equals(summary.getIsCurrent());
        summaryRepository.delete(summary);
        log.info("Deleted meeting summary id={} for meetingId={}", summaryId, meetingId);

        // If the current summary was deleted, promote the latest remaining completed summary
        if (wasCurrent) {
            List<MeetingSummary> remaining = summaryRepository.findByMeetingIdOrderByVersionDesc(meetingId);
            for (MeetingSummary rem : remaining) {
                if (rem.getStatus() == SummaryStatus.COMPLETED) {
                    rem.setIsCurrent(true);
                    summaryRepository.save(rem);
                    log.info("Promoted summary id={} (version={}) to current for meetingId={}", rem.getId(), rem.getVersion(), meetingId);
                    break;
                }
            }
        }
    }
}

