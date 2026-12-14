package standnote_backend.openquestion.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.actionitem.enums.QuestionStatus;
import standnote_backend.entity.organization.OrganizationMember;
import standnote_backend.entity.organization.OrganizationRole;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.meeting.repository.MeetingRepository;
import standnote_backend.openquestion.dto.OpenQuestionResponseDto;
import standnote_backend.openquestion.entity.OpenQuestion;
import standnote_backend.openquestion.repository.OpenQuestionRepository;
import standnote_backend.repository.UserRepository;
import standnote_backend.service.TenantSecurityService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OpenQuestionService {

    private final OpenQuestionRepository questionRepository;
    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final TenantSecurityService tenantSecurityService;

    @Transactional(readOnly = true)
    public List<OpenQuestionResponseDto> listQuestions(UUID meetingId, UUID currentUserId, QuestionStatus status) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found"));

        tenantSecurityService.requireMembership(meeting.getOrganization().getId(), currentUserId);

        List<OpenQuestion> list = (status != null)
                ? questionRepository.findByMeetingIdAndStatusOrderByCreatedAtAsc(meetingId, status)
                : questionRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);

        return list.stream().map(OpenQuestionResponseDto::fromEntity).toList();
    }

    @Transactional
    public OpenQuestionResponseDto resolveQuestion(UUID questionId, UUID currentUserId) {
        OpenQuestion question = questionRepository.findByIdWithDetails(questionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Open question not found"));

        UUID orgId = question.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot resolve questions");
        }

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        question.setStatus(QuestionStatus.RESOLVED);
        question.setResolvedBy(user);
        question.setResolvedAt(Instant.now());

        question = questionRepository.save(question);
        log.info("Open question {} resolved by userId={}", questionId, currentUserId);

        return OpenQuestionResponseDto.fromEntity(question);
    }

    @Transactional
    public void deleteQuestion(UUID questionId, UUID currentUserId) {
        OpenQuestion question = questionRepository.findByIdWithDetails(questionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Open question not found"));

        UUID orgId = question.getOrganization().getId();
        OrganizationMember member = tenantSecurityService.requireMembership(orgId, currentUserId);
        if (member.getRole() == OrganizationRole.VIEWER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: viewers cannot delete open questions");
        }

        questionRepository.delete(question);
        log.info("Deleted open question id={} by userId={}", questionId, currentUserId);
    }
}

