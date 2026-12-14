package standnote_backend.openquestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import standnote_backend.actionitem.enums.QuestionStatus;
import standnote_backend.entity.organization.Organization;
import standnote_backend.entity.user.User;
import standnote_backend.meeting.entity.Meeting;
import standnote_backend.transcription.entity.TranscriptSegment;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "open_questions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "meeting_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_open_questions_meeting")
    )
    private Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "organization_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_open_questions_organization")
    )
    private Organization organization;

    @Column(name = "question", nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(name = "context", columnDefinition = "TEXT")
    private String context;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private QuestionStatus status = QuestionStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "source_transcript_segment_id",
        foreignKey = @ForeignKey(name = "fk_open_questions_segment")
    )
    private TranscriptSegment sourceTranscriptSegment;

    @Column(name = "source_text", columnDefinition = "TEXT")
    private String sourceText;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "resolved_by",
        foreignKey = @ForeignKey(name = "fk_open_questions_resolved_by")
    )
    private User resolvedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OpenQuestion that)) return false;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}

