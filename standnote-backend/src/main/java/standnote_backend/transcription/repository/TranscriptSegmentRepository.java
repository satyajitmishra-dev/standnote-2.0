package standnote_backend.transcription.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import standnote_backend.transcription.entity.TranscriptSegment;

import java.util.List;
import java.util.UUID;

@Repository
public interface TranscriptSegmentRepository extends JpaRepository<TranscriptSegment, UUID> {

    Page<TranscriptSegment> findByTranscriptionIdOrderBySequenceNumberAsc(UUID transcriptionId, Pageable pageable);

    List<TranscriptSegment> findByTranscriptionIdOrderBySequenceNumberAsc(UUID transcriptionId);

    void deleteByTranscriptionId(UUID transcriptionId);
}

