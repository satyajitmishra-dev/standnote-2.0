package standnote_backend.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.user.User;
import standnote_backend.exception.ApiException;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.notification.dto.NotificationResponseDto;
import standnote_backend.notification.entity.Notification;
import standnote_backend.notification.enums.NotificationType;
import standnote_backend.notification.repository.NotificationRepository;
import standnote_backend.service.TenantSecurityService;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final TenantSecurityService tenantSecurityService;

    @Transactional
    public void createNotificationIfNotExists(
            User user,
            Organization organization,
            Meeting meeting,
            NotificationType type,
            String title,
            String message,
            String dedupKey
    ) {
        if (user == null || organization == null) {
            return;
        }
        if (dedupKey != null && notificationRepository.findByDedupKey(dedupKey).isPresent()) {
            return;
        }

        Notification notification = Notification.builder()
                .user(user)
                .organization(organization)
                .meeting(meeting)
                .type(type)
                .title(title)
                .message(message)
                .dedupKey(dedupKey)
                .build();

        try {
            notificationRepository.saveAndFlush(notification);
        } catch (DataIntegrityViolationException ignored) {
            // Unique dedup_key constraint prevented duplicate notification under concurrency
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponseDto> listNotifications(UUID userId, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return page.map(NotificationResponseDto::from);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponseDto markAsRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));

        tenantSecurityService.requireMembership(notification.getOrganization().getId(), userId);

        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            notification = notificationRepository.saveAndFlush(notification);
        }
        return NotificationResponseDto.from(notification);
    }

    @Transactional
    public int markAllAsRead(UUID userId) {
        return notificationRepository.markAllAsReadByUserId(userId, Instant.now());
    }

    @Transactional
    public void deleteNotification(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));

        tenantSecurityService.requireMembership(notification.getOrganization().getId(), userId);
        notificationRepository.delete(notification);
    }
}
