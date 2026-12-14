package standnote_backend.actionitem.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.actionitem.dto.ExtractedOutcomesDto;
import standnote_backend.actionitem.entity.ActionExtractionJob;
import standnote_backend.actionitem.entity.ActionItem;
import standnote_backend.actionitem.enums.ActionItemStatus;
import standnote_backend.actionitem.enums.ActionPriority;
import standnote_backend.actionitem.enums.ExtractionStatus;
import standnote_backend.actionitem.enums.QuestionStatus;
import standnote_backend.actionitem.repository.ActionExtractionJobRepository;
import standnote_backend.actionitem.repository.ActionItemRepository;
import standnote_backend.decision.entity.MeetingDecision;
import standnote_backend.decision.repository.MeetingDecisionRepository;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.user.User;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.openquestion.entity.OpenQuestion;
import standnote_backend.openquestion.repository.OpenQuestionRepository;
import standnote_backend.repository.OrganizationMemberRepository;
import standnote_backend.repository.UserRepository;
import standnote_backend.transcription.entity.TranscriptSegment;
import standnote_backend.transcription.repository.TranscriptSegmentRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActionExtractionStateService {

    private final ActionExtractionJobRepository jobRepository;
    private final ActionItemRepository actionItemRepository;
    private final MeetingDecisionRepository decisionRepository;
    private final OpenQuestionRepository questionRepository;
    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final OrganizationMemberRepository memberRepository;
    private final TranscriptSegmentRepository segmentRepository;

    @Transactional
    public ActionExtractionJob markProcessing(UUID jobId) {
        ActionExtractionJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Extraction job not found: " + jobId));

        job.setStatus(ExtractionStatus.PROCESSING);
        job.setStartedAt(Instant.now());
        job.setErrorCode(null);
        job.setErrorMessage(null);
        return jobRepository.save(job);
    }

    @Transactional
    public void persistExtractedOutcomes(UUID jobId, UUID meetingId, UUID currentUserId, UUID transcriptionId, ExtractedOutcomesDto outcomes) {
        ActionExtractionJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Extraction job not found: " + jobId));

        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found: " + meetingId));

        Organization organization = meeting.getOrganization();
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + currentUserId));

        // Build segment sequence map for source attribution if transcriptionId is present
        Map<Integer, TranscriptSegment> segmentMap = new HashMap<>();
        if (transcriptionId != null) {
            List<TranscriptSegment> segments = segmentRepository.findByTranscriptionIdOrderBySequenceNumberAsc(transcriptionId);
            for (TranscriptSegment seg : segments) {
                segmentMap.put(seg.getSequenceNumber(), seg);
            }
        }

        // Build member lookup by full name (case-insensitive) scoped strictly to this organization
        Map<String, User> memberNameMap = new HashMap<>();
        List<OrganizationMember> members = memberRepository
                .findAllByOrganizationIdWithUser(organization.getId(), Pageable.unpaged())
                .getContent();
        for (OrganizationMember m : members) {
            if (m.getUser() != null && m.getUser().getFullName() != null) {
                memberNameMap.put(m.getUser().getFullName().trim().toLowerCase(), m.getUser());
            }
        }

        // 1. REGENERATION SAFEGUARD: Delete unedited AI action items, preserving manually edited ones!
        List<ActionItem> uneditedItems = actionItemRepository.findByMeetingIdAndIsManuallyEditedFalse(meetingId);
        if (!uneditedItems.isEmpty()) {
            actionItemRepository.deleteAll(uneditedItems);
            log.info("Removed {} unedited AI action items prior to re-extraction (preserved manually edited tasks)", uneditedItems.size());
        }

        // 2. Persist new Action Items
        List<ActionItem> newActionItems = new ArrayList<>();
        if (outcomes != null && outcomes.getActionItems() != null) {
            for (ExtractedOutcomesDto.ExtractedActionItemDto itemDto : outcomes.getActionItems()) {
                if (itemDto.getTitle() == null || itemDto.getTitle().isBlank()) continue;

                // Safe assignee resolution: only link User if confident full name match exists within organization
                User matchedAssignee = null;
                String rawName = itemDto.getAssigneeName() != null ? itemDto.getAssigneeName().trim() : null;
                if (rawName != null && !rawName.isBlank()) {
                    matchedAssignee = memberNameMap.get(rawName.toLowerCase());
                }

                // Parse due date safely
                LocalDate parsedDueDate = null;
                if (itemDto.getDueDate() != null && !itemDto.getDueDate().isBlank()) {
                    try {
                        parsedDueDate = LocalDate.parse(itemDto.getDueDate().trim());
                    } catch (Exception ignored) {
                        log.debug("Unable to parse ISO due date: '{}'", itemDto.getDueDate());
                    }
                }

                // Parse priority safely
                ActionPriority priority = ActionPriority.MEDIUM;
                if (itemDto.getPriority() != null) {
                    try {
                        priority = ActionPriority.valueOf(itemDto.getPriority().toUpperCase().trim());
                    } catch (Exception ignored) {
                        priority = ActionPriority.MEDIUM;
                    }
                }

                // Source segment attribution
                TranscriptSegment sourceSegment = null;
                if (itemDto.getSequenceNumber() != null) {
                    sourceSegment = segmentMap.get(itemDto.getSequenceNumber());
                }

                BigDecimal confidence = itemDto.getConfidenceScore() != null
                        ? BigDecimal.valueOf(Math.min(1.0, Math.max(0.0, itemDto.getConfidenceScore())))
                        : BigDecimal.valueOf(0.85);

                ActionItem entity = ActionItem.builder()
                        .meeting(meeting)
                        .organization(organization)
                        .title(itemDto.getTitle().trim())
                        .description(itemDto.getDescription() != null ? itemDto.getDescription().trim() : null)
                        .assigneeUser(matchedAssignee)
                        .assigneeName(rawName)
                        .dueDate(parsedDueDate)
                        .priority(priority)
                        .status(ActionItemStatus.OPEN)
                        .sourceTranscriptSegment(sourceSegment)
                        .sourceText(itemDto.getSourceText() != null ? itemDto.getSourceText().trim() : null)
                        .confidenceScore(confidence)
                        .isManuallyEdited(false)
                        .createdBy(currentUser)
                        .build();

                newActionItems.add(entity);
            }
            actionItemRepository.saveAll(newActionItems);
            log.info("Persisted {} new extracted action items for meetingId={}", newActionItems.size(), meetingId);
        }

        // 3. Persist Decisions (refresh decisions for meeting)
        decisionRepository.deleteByMeetingId(meetingId);
        List<MeetingDecision> newDecisions = new ArrayList<>();
        if (outcomes != null && outcomes.getDecisions() != null) {
            for (ExtractedOutcomesDto.ExtractedDecisionDto decDto : outcomes.getDecisions()) {
                if (decDto.getTitle() == null || decDto.getTitle().isBlank()) continue;

                TranscriptSegment sourceSegment = decDto.getSequenceNumber() != null ? segmentMap.get(decDto.getSequenceNumber()) : null;
                BigDecimal confidence = decDto.getConfidenceScore() != null
                        ? BigDecimal.valueOf(Math.min(1.0, Math.max(0.0, decDto.getConfidenceScore())))
                        : BigDecimal.valueOf(0.90);

                MeetingDecision decision = MeetingDecision.builder()
                        .meeting(meeting)
                        .organization(organization)
                        .title(decDto.getTitle().trim())
                        .description(decDto.getDescription() != null ? decDto.getDescription().trim() : decDto.getTitle().trim())
                        .sourceTranscriptSegment(sourceSegment)
                        .sourceText(decDto.getSourceText() != null ? decDto.getSourceText().trim() : null)
                        .confidenceScore(confidence)
                        .build();

                newDecisions.add(decision);
            }
            decisionRepository.saveAll(newDecisions);
            log.info("Persisted {} new meeting decisions for meetingId={}", newDecisions.size(), meetingId);
        }

        // 4. Persist Open Questions
        questionRepository.deleteByMeetingId(meetingId);
        List<OpenQuestion> newQuestions = new ArrayList<>();
        if (outcomes != null && outcomes.getOpenQuestions() != null) {
            for (ExtractedOutcomesDto.ExtractedQuestionDto qDto : outcomes.getOpenQuestions()) {
                if (qDto.getQuestion() == null || qDto.getQuestion().isBlank()) continue;

                TranscriptSegment sourceSegment = qDto.getSequenceNumber() != null ? segmentMap.get(qDto.getSequenceNumber()) : null;

                OpenQuestion question = OpenQuestion.builder()
                        .meeting(meeting)
                        .organization(organization)
                        .question(qDto.getQuestion().trim())
                        .context(qDto.getContext() != null ? qDto.getContext().trim() : null)
                        .status(QuestionStatus.OPEN)
                        .sourceTranscriptSegment(sourceSegment)
                        .sourceText(qDto.getSourceText() != null ? qDto.getSourceText().trim() : null)
                        .build();

                newQuestions.add(question);
            }
            questionRepository.saveAll(newQuestions);
            log.info("Persisted {} new open questions for meetingId={}", newQuestions.size(), meetingId);
        }

        // 5. Complete Job
        job.setStatus(ExtractionStatus.COMPLETED);
        job.setItemsExtracted(newActionItems.size());
        job.setDecisionsExtracted(newDecisions.size());
        job.setQuestionsExtracted(newQuestions.size());
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
        log.info("Extraction job {} marked as COMPLETED for meetingId={}", jobId, meetingId);
    }

    @Transactional
    public void markFailed(UUID jobId, String errorCode, String errorMessage) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(ExtractionStatus.FAILED);
            job.setErrorCode(errorCode != null ? errorCode : "EXTRACTION_FAILED");
            if (errorMessage != null) {
                job.setErrorMessage(errorMessage.length() > 950 ? errorMessage.substring(0, 950) : errorMessage);
            } else {
                job.setErrorMessage("Unknown failure during action item extraction");
            }
            job.setCompletedAt(Instant.now());
            jobRepository.save(job);
            log.warn("Extraction job {} marked as FAILED with code={}: {}", jobId, errorCode, errorMessage);
        });
    }
}

