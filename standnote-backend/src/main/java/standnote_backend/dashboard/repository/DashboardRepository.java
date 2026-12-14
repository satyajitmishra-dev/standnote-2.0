package standnote_backend.dashboard.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import standnote_backend.dashboard.dto.DashboardOverviewResponseDto;
import standnote_backend.dashboard.dto.MeetingActivityResponseDto;
import standnote_backend.dashboard.dto.OrganizationInsightsResponseDto;
import standnote_backend.recording.enums.RecordingStatus;
import standnote_backend.transcription.enums.TranscriptionStatus;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class DashboardRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    /**
     * Aggregates overview statistics for the given organization in targeted, index-backed queries.
     */
    public DashboardOverviewResponseDto getOverview(UUID organizationId) {
        MapSqlParameterSource params = new MapSqlParameterSource("orgId", organizationId);

        // 1. Meeting counts
        String meetingSql = """
                SELECT 
                    COUNT(*) AS total_meetings,
                    COUNT(CASE WHEN status = 'COMPLETED' THEN 1 END) AS completed_meetings,
                    COUNT(CASE WHEN status = 'SCHEDULED' THEN 1 END) AS scheduled_meetings
                FROM meetings 
                WHERE organization_id = :orgId
                """;

        Map<String, Object> meetingRow = jdbcTemplate.queryForMap(meetingSql, params);
        long totalMeetings = ((Number) meetingRow.get("total_meetings")).longValue();
        long completedMeetings = ((Number) meetingRow.get("completed_meetings")).longValue();
        long scheduledMeetings = ((Number) meetingRow.get("scheduled_meetings")).longValue();

        // 2. Recording counts and total duration
        String recordingSql = """
                SELECT 
                    COUNT(*) AS total_recordings,
                    COALESCE(SUM(CASE WHEN status IN ('STOPPED', 'UPLOADED') THEN duration_seconds ELSE 0 END), 0) AS total_duration
                FROM recording_sessions 
                WHERE organization_id = :orgId
                """;

        Map<String, Object> recordingRow = jdbcTemplate.queryForMap(recordingSql, params);
        long totalRecordings = ((Number) recordingRow.get("total_recordings")).longValue();
        long totalMeetingDurationSeconds = ((Number) recordingRow.get("total_duration")).longValue();

        // 3. Completed transcriptions
        String transcriptionSql = """
                SELECT COUNT(t.id) AS completed_transcriptions
                FROM transcriptions t
                JOIN recording_sessions r ON r.id = t.recording_session_id
                WHERE r.organization_id = :orgId AND t.status = 'COMPLETED'
                """;

        Long completedTranscriptions = jdbcTemplate.queryForObject(transcriptionSql, params, Long.class);
        if (completedTranscriptions == null) completedTranscriptions = 0L;

        // 4. Generated summaries (current completed summaries)
        String summarySql = """
                SELECT COUNT(s.id) AS generated_summaries
                FROM meeting_summaries s
                JOIN meetings m ON m.id = s.meeting_id
                WHERE m.organization_id = :orgId AND s.status = 'COMPLETED' AND s.is_current = true
                """;

        Long generatedSummaries = jdbcTemplate.queryForObject(summarySql, params, Long.class);
        if (generatedSummaries == null) generatedSummaries = 0L;

        // 5. Action items counts
        String actionItemSql = """
                SELECT 
                    COUNT(*) AS total_action_items,
                    COUNT(CASE WHEN status IN ('OPEN', 'IN_PROGRESS') THEN 1 END) AS pending_action_items,
                    COUNT(CASE WHEN status = 'COMPLETED' THEN 1 END) AS completed_action_items
                FROM action_items 
                WHERE organization_id = :orgId
                """;

        Map<String, Object> actionItemRow = jdbcTemplate.queryForMap(actionItemSql, params);
        long totalActionItems = ((Number) actionItemRow.get("total_action_items")).longValue();
        long pendingActionItems = ((Number) actionItemRow.get("pending_action_items")).longValue();
        long completedActionItems = ((Number) actionItemRow.get("completed_action_items")).longValue();

        return DashboardOverviewResponseDto.builder()
                .totalMeetings(totalMeetings)
                .completedMeetings(completedMeetings)
                .scheduledMeetings(scheduledMeetings)
                .totalRecordings(totalRecordings)
                .completedTranscriptions(completedTranscriptions)
                .generatedSummaries(generatedSummaries)
                .totalActionItems(totalActionItems)
                .pendingActionItems(pendingActionItems)
                .completedActionItems(completedActionItems)
                .totalMeetingDurationSeconds(totalMeetingDurationSeconds)
                .build();
    }

    /**
     * Batch query: Returns the set of meeting IDs that have a current completed summary.
     */
    public Set<UUID> findMeetingsWithSummary(Collection<UUID> meetingIds) {
        if (meetingIds == null || meetingIds.isEmpty()) {
            return Collections.emptySet();
        }

        MapSqlParameterSource params = new MapSqlParameterSource("meetingIds", meetingIds);
        String sql = """
                SELECT DISTINCT meeting_id 
                FROM meeting_summaries 
                WHERE meeting_id IN (:meetingIds) AND status = 'COMPLETED' AND is_current = true
                """;

        List<UUID> result = jdbcTemplate.query(sql, params, (rs, rowNum) -> (UUID) rs.getObject("meeting_id"));
        return new HashSet<>(result);
    }

    /**
     * Batch query: Returns the latest recording session status for each meeting.
     */
    public Map<UUID, RecordingStatus> findLatestRecordingStatuses(Collection<UUID> meetingIds) {
        if (meetingIds == null || meetingIds.isEmpty()) {
            return Collections.emptyMap();
        }

        MapSqlParameterSource params = new MapSqlParameterSource("meetingIds", meetingIds);
        String sql = """
                SELECT meeting_id, status FROM (
                    SELECT meeting_id, status, 
                           ROW_NUMBER() OVER (PARTITION BY meeting_id ORDER BY created_at DESC) AS rn
                    FROM recording_sessions 
                    WHERE meeting_id IN (:meetingIds)
                ) ranked WHERE rn = 1
                """;

        Map<UUID, RecordingStatus> statusMap = new HashMap<>();
        jdbcTemplate.query(sql, params, rs -> {
            UUID meetingId = (UUID) rs.getObject("meeting_id");
            String statusStr = rs.getString("status");
            if (statusStr != null) {
                try {
                    statusMap.put(meetingId, RecordingStatus.valueOf(statusStr));
                } catch (IllegalArgumentException ignored) {}
            }
        });

        return statusMap;
    }

    /**
     * Batch query: Returns the latest transcription status for each meeting.
     */
    public Map<UUID, TranscriptionStatus> findLatestTranscriptionStatuses(Collection<UUID> meetingIds) {
        if (meetingIds == null || meetingIds.isEmpty()) {
            return Collections.emptyMap();
        }

        MapSqlParameterSource params = new MapSqlParameterSource("meetingIds", meetingIds);
        String sql = """
                SELECT r.meeting_id, ranked.status FROM (
                    SELECT recording_session_id, status,
                           ROW_NUMBER() OVER (PARTITION BY recording_session_id ORDER BY created_at DESC) AS rn
                    FROM transcriptions
                    WHERE recording_session_id IN (
                        SELECT id FROM recording_sessions WHERE meeting_id IN (:meetingIds)
                    )
                ) ranked
                JOIN recording_sessions r ON r.id = ranked.recording_session_id
                WHERE ranked.rn = 1
                """;

        Map<UUID, TranscriptionStatus> statusMap = new HashMap<>();
        jdbcTemplate.query(sql, params, rs -> {
            UUID meetingId = (UUID) rs.getObject("meeting_id");
            String statusStr = rs.getString("status");
            if (statusStr != null) {
                try {
                    statusMap.put(meetingId, TranscriptionStatus.valueOf(statusStr));
                } catch (IllegalArgumentException ignored) {}
            }
        });

        return statusMap;
    }

    /**
     * Aggregates meeting activity in time-bucketed intervals (day, week, month) using PostgreSQL date_trunc.
     */
    public List<MeetingActivityResponseDto> getActivityBuckets(
            UUID organizationId,
            Instant startInstant,
            Instant endInstant,
            String interval) {

        String pgInterval;
        String dateFormat;

        switch (interval.toLowerCase()) {
            case "week" -> {
                pgInterval = "week";
                dateFormat = "YYYY-MM-DD"; // Monday of the week
            }
            case "month" -> {
                pgInterval = "month";
                dateFormat = "YYYY-MM";
            }
            default -> {
                pgInterval = "day";
                dateFormat = "YYYY-MM-DD";
            }
        }

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("orgId", organizationId)
                .addValue("startInstant", Timestamp.from(startInstant))
                .addValue("endInstant", Timestamp.from(endInstant));

        // Group meetings by interval
        String meetingSql = String.format("""
                SELECT 
                    to_char(date_trunc('%s', m.created_at AT TIME ZONE 'UTC'), '%s') AS period,
                    COUNT(m.id) AS meeting_count,
                    COUNT(CASE WHEN m.status = 'COMPLETED' THEN 1 END) AS completed_count
                FROM meetings m
                WHERE m.organization_id = :orgId
                  AND m.created_at >= :startInstant
                  AND m.created_at <= :endInstant
                GROUP BY date_trunc('%s', m.created_at AT TIME ZONE 'UTC')
                ORDER BY date_trunc('%s', m.created_at AT TIME ZONE 'UTC') ASC
                """, pgInterval, dateFormat, pgInterval, pgInterval);

        Map<String, MeetingActivityResponseDto> buckets = new LinkedHashMap<>();

        jdbcTemplate.query(meetingSql, params, rs -> {
            String period = rs.getString("period");
            long meetingCount = rs.getLong("meeting_count");
            long completedCount = rs.getLong("completed_count");

            buckets.put(period, MeetingActivityResponseDto.builder()
                    .period(period)
                    .meetingCount(meetingCount)
                    .completedMeetingCount(completedCount)
                    .recordingCount(0L)
                    .totalDurationSeconds(0L)
                    .build());
        });

        // Group recordings by interval
        String recordingSql = String.format("""
                SELECT 
                    to_char(date_trunc('%s', r.created_at AT TIME ZONE 'UTC'), '%s') AS period,
                    COUNT(r.id) AS recording_count,
                    COALESCE(SUM(CASE WHEN r.status IN ('STOPPED', 'UPLOADED') THEN r.duration_seconds ELSE 0 END), 0) AS total_duration
                FROM recording_sessions r
                WHERE r.organization_id = :orgId
                  AND r.created_at >= :startInstant
                  AND r.created_at <= :endInstant
                GROUP BY date_trunc('%s', r.created_at AT TIME ZONE 'UTC')
                ORDER BY date_trunc('%s', r.created_at AT TIME ZONE 'UTC') ASC
                """, pgInterval, dateFormat, pgInterval, pgInterval);

        jdbcTemplate.query(recordingSql, params, rs -> {
            String period = rs.getString("period");
            long recordingCount = rs.getLong("recording_count");
            long totalDuration = rs.getLong("total_duration");

            MeetingActivityResponseDto bucket = buckets.get(period);
            if (bucket != null) {
                bucket.setRecordingCount(recordingCount);
                bucket.setTotalDurationSeconds(totalDuration);
            } else {
                buckets.put(period, MeetingActivityResponseDto.builder()
                        .period(period)
                        .meetingCount(0L)
                        .completedMeetingCount(0L)
                        .recordingCount(recordingCount)
                        .totalDurationSeconds(totalDuration)
                        .build());
            }
        });

        return buckets.values().stream().toList();
    }

    /**
     * Aggregates organization-level insights including rates, average duration, peak hours, and busiest days.
     */
    public OrganizationInsightsResponseDto getInsights(UUID organizationId) {
        MapSqlParameterSource params = new MapSqlParameterSource("orgId", organizationId);

        // 1. Meeting counts & completion rate
        String meetingSql = """
                SELECT 
                    COUNT(*) AS total_meetings,
                    COUNT(CASE WHEN status = 'COMPLETED' THEN 1 END) AS completed_meetings
                FROM meetings 
                WHERE organization_id = :orgId
                """;

        Map<String, Object> meetingRow = jdbcTemplate.queryForMap(meetingSql, params);
        long totalMeetings = ((Number) meetingRow.get("total_meetings")).longValue();
        long completedMeetings = ((Number) meetingRow.get("completed_meetings")).longValue();
        double meetingCompletionRate = totalMeetings > 0
                ? Math.round(((double) completedMeetings / totalMeetings) * 10000.0) / 100.0
                : 0.0;

        // 2. Action items counts & completion rate
        String actionItemSql = """
                SELECT 
                    COUNT(*) AS total_action_items,
                    COUNT(CASE WHEN status = 'COMPLETED' THEN 1 END) AS completed_action_items,
                    COUNT(CASE WHEN status IN ('OPEN', 'IN_PROGRESS') THEN 1 END) AS pending_action_items
                FROM action_items 
                WHERE organization_id = :orgId
                """;

        Map<String, Object> actionItemRow = jdbcTemplate.queryForMap(actionItemSql, params);
        long totalActionItems = ((Number) actionItemRow.get("total_action_items")).longValue();
        long completedActionItems = ((Number) actionItemRow.get("completed_action_items")).longValue();
        long pendingActionItemCount = ((Number) actionItemRow.get("pending_action_items")).longValue();
        double actionItemCompletionRate = totalActionItems > 0
                ? Math.round(((double) completedActionItems / totalActionItems) * 10000.0) / 100.0
                : 0.0;

        // 3. Average duration of completed recording sessions
        String avgDurationSql = """
                SELECT COALESCE(AVG(duration_seconds), 0) AS avg_duration
                FROM recording_sessions
                WHERE organization_id = :orgId AND status IN ('STOPPED', 'UPLOADED') AND duration_seconds > 0
                """;

        Number avgDurationNum = jdbcTemplate.queryForObject(avgDurationSql, params, Number.class);
        long averageMeetingDurationSeconds = avgDurationNum != null ? Math.round(avgDurationNum.doubleValue()) : 0L;

        // 4. Transcription totals and completed
        String transcriptionSql = """
                SELECT 
                    COUNT(t.id) AS total_transcriptions,
                    COUNT(CASE WHEN t.status = 'COMPLETED' THEN 1 END) AS completed_transcriptions
                FROM transcriptions t
                JOIN recording_sessions r ON r.id = t.recording_session_id
                WHERE r.organization_id = :orgId
                """;

        Map<String, Object> transcriptionRow = jdbcTemplate.queryForMap(transcriptionSql, params);
        long totalTranscriptions = ((Number) transcriptionRow.get("total_transcriptions")).longValue();
        long completedTranscriptions = ((Number) transcriptionRow.get("completed_transcriptions")).longValue();
        double transcriptionCompletionRate = totalTranscriptions > 0
                ? Math.round(((double) completedTranscriptions / totalTranscriptions) * 10000.0) / 100.0
                : 0.0;

        // 5. Summary generation rate: Completed meetings with a completed summary / completed meetings
        String summaryCoverageSql = """
                SELECT COUNT(DISTINCT s.meeting_id) AS covered_meetings
                FROM meeting_summaries s
                JOIN meetings m ON m.id = s.meeting_id
                WHERE m.organization_id = :orgId AND s.status = 'COMPLETED' AND m.status = 'COMPLETED'
                """;

        Long coveredMeetings = jdbcTemplate.queryForObject(summaryCoverageSql, params, Long.class);
        if (coveredMeetings == null) coveredMeetings = 0L;
        double summaryGenerationRate = completedMeetings > 0
                ? Math.round(((double) coveredMeetings / completedMeetings) * 10000.0) / 100.0
                : 0.0;

        // 6. Busiest day of week (by scheduled_at or created_at)
        String busiestDaySql = """
                SELECT TRIM(to_char(COALESCE(scheduled_at, created_at) AT TIME ZONE 'UTC', 'Day')) AS day_name,
                       COUNT(*) AS day_count
                FROM meetings
                WHERE organization_id = :orgId
                GROUP BY day_name
                ORDER BY day_count DESC
                LIMIT 1
                """;

        List<String> dayResult = jdbcTemplate.query(busiestDaySql, params, (rs, rowNum) -> rs.getString("day_name").toUpperCase());
        String busiestDayOfWeek = dayResult.isEmpty() ? "NONE" : dayResult.getFirst();

        // 7. Peak meeting hour (0-23 UTC)
        String peakHourSql = """
                SELECT EXTRACT(HOUR FROM COALESCE(scheduled_at, created_at) AT TIME ZONE 'UTC')::int AS hour_val,
                       COUNT(*) AS hour_count
                FROM meetings
                WHERE organization_id = :orgId
                GROUP BY hour_val
                ORDER BY hour_count DESC
                LIMIT 1
                """;

        List<Integer> hourResult = jdbcTemplate.query(peakHourSql, params, (rs, rowNum) -> rs.getInt("hour_val"));
        Integer peakMeetingHour = hourResult.isEmpty() ? null : hourResult.getFirst();

        return OrganizationInsightsResponseDto.builder()
                .totalMeetings(totalMeetings)
                .completedMeetings(completedMeetings)
                .meetingCompletionRate(meetingCompletionRate)
                .totalActionItems(totalActionItems)
                .completedActionItems(completedActionItems)
                .pendingActionItemCount(pendingActionItemCount)
                .actionItemCompletionRate(actionItemCompletionRate)
                .averageMeetingDurationSeconds(averageMeetingDurationSeconds)
                .totalTranscriptions(totalTranscriptions)
                .completedTranscriptions(completedTranscriptions)
                .transcriptionCompletionRate(transcriptionCompletionRate)
                .summaryGenerationRate(summaryGenerationRate)
                .busiestDayOfWeek(busiestDayOfWeek)
                .peakMeetingHour(peakMeetingHour)
                .build();
    }
}
