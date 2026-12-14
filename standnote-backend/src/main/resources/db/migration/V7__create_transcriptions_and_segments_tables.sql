-- ============================================================================
-- Migration: V7__create_transcriptions_and_segments_tables.sql
-- Description: Create transcriptions and transcript_segments tables
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE transcriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recording_session_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    provider VARCHAR(50) NOT NULL DEFAULT 'OPENAI_WHISPER',
    model VARCHAR(50) NOT NULL DEFAULT 'whisper-1',
    language VARCHAR(20),
    transcript_text TEXT,
    duration_seconds BIGINT,
    error_code VARCHAR(50),
    error_message VARCHAR(1000),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transcriptions_recording_session FOREIGN KEY (recording_session_id)
        REFERENCES recording_sessions (id) ON DELETE CASCADE,
    CONSTRAINT chk_transcriptions_status CHECK (status IN (
        'PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'CANCELLED'
    )),
    CONSTRAINT chk_transcriptions_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0)
);

-- Indexes for transcriptions
CREATE INDEX idx_transcriptions_recording_session_id ON transcriptions (recording_session_id);
CREATE INDEX idx_transcriptions_status ON transcriptions (status);
CREATE INDEX idx_transcriptions_session_created_at ON transcriptions (recording_session_id, created_at DESC);

CREATE TABLE transcript_segments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transcription_id UUID NOT NULL,
    sequence_number INT NOT NULL,
    start_time_seconds DOUBLE PRECISION NOT NULL,
    end_time_seconds DOUBLE PRECISION NOT NULL,
    text TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transcript_segments_transcription FOREIGN KEY (transcription_id)
        REFERENCES transcriptions (id) ON DELETE CASCADE,
    CONSTRAINT chk_transcript_segments_time CHECK (start_time_seconds >= 0 AND end_time_seconds >= start_time_seconds)
);

-- Indexes for transcript segments
CREATE INDEX idx_transcript_segments_transcription_id ON transcript_segments (transcription_id);
CREATE INDEX idx_transcript_segments_seq ON transcript_segments (transcription_id, sequence_number ASC);

