-- ============================================================================
-- Migration: V8__create_meeting_summaries_tables.sql
-- Description: Create meeting_summaries table for AI meeting intelligence
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE meeting_summaries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL,
    transcription_id UUID NOT NULL,
    version INT NOT NULL DEFAULT 1,
    is_current BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    provider VARCHAR(50) NOT NULL DEFAULT 'GEMINI',
    model_name VARCHAR(50) NOT NULL DEFAULT 'gemini-2.5-flash',
    prompt_version VARCHAR(20) NOT NULL DEFAULT 'v1.0',
    language VARCHAR(20) NOT NULL DEFAULT 'en',
    executive_summary TEXT,
    summary_text TEXT,
    structured_content JSONB,
    error_code VARCHAR(50),
    error_message VARCHAR(1000),
    generated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_meeting_summaries_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_summaries_transcription FOREIGN KEY (transcription_id)
        REFERENCES transcriptions (id) ON DELETE CASCADE,
    CONSTRAINT chk_meeting_summaries_status CHECK (status IN (
        'PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'CANCELLED'
    )),
    CONSTRAINT chk_meeting_summaries_version CHECK (version >= 1)
);

-- Indexes for meeting_summaries
CREATE INDEX idx_meeting_summaries_meeting_id ON meeting_summaries (meeting_id);
CREATE INDEX idx_meeting_summaries_transcription_id ON meeting_summaries (transcription_id);
CREATE INDEX idx_meeting_summaries_meeting_current ON meeting_summaries (meeting_id, is_current);
CREATE INDEX idx_meeting_summaries_meeting_version ON meeting_summaries (meeting_id, version DESC);
CREATE INDEX idx_meeting_summaries_status ON meeting_summaries (status);

