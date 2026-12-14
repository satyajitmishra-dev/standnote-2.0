package standnote_backend.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import standnote_backend.notification.entity.Notification;
import standnote_backend.notification.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDto {

    private UUID id;
    private UUID organizationId;
    private UUID meetingId;
    private NotificationType type;
    private String title;
    private String message;
    private Instant readAt;
    private Instant createdAt;

    public static NotificationResponseDto from(Notification notification) {
        return NotificationResponseDto.builder()
                .id(notification.getId())
                .organizationId(notification.getOrganization() != null ? notification.getOrganization().getId() : null)
                .meetingId(notification.getMeeting() != null ? notification.getMeeting().getId() : null)
                .type(notification.getType())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .readAt(notification.getReadAt())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
