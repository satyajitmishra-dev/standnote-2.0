-- ============================================================================
-- Migration: V5__create_recording_sessions_table.sql
-- Description: Create recording_sessions table for meeting recording lifecycle
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE recording_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL,
    organization_id UUID NOT NULL,
    created_by UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    started_at TIMESTAMPTZ,
    stopped_at TIMESTAMPTZ,
    duration_seconds BIGINT,
    file_name VARCHAR(255),
    mime_type VARCHAR(100),
    file_size_bytes BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_recording_sessions_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT fk_recording_sessions_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_recording_sessions_created_by FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_recording_sessions_status CHECK (status IN (
        'CREATED', 'RECORDING', 'STOPPED', 'UPLOADING', 'UPLOADED', 'FAILED', 'CANCELLED'
    )),
    CONSTRAINT chk_recording_sessions_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
    CONSTRAINT chk_recording_sessions_file_size CHECK (file_size_bytes IS NULL OR file_size_bytes >= 0)
);

-- Foreign key indexes
CREATE INDEX idx_recording_sessions_meeting_id ON recording_sessions (meeting_id);
CREATE INDEX idx_recording_sessions_organization_id ON recording_sessions (organization_id);
CREATE INDEX idx_recording_sessions_created_by ON recording_sessions (created_by);

-- Single-column indexes
CREATE INDEX idx_recording_sessions_status ON recording_sessions (status);

-- Composite indexes for common query patterns
CREATE INDEX idx_recording_sessions_meeting_created_at ON recording_sessions (meeting_id, created_at DESC);
CREATE INDEX idx_recording_sessions_org_status ON recording_sessions (organization_id, status);
CREATE INDEX idx_recording_sessions_meeting_status ON recording_sessions (meeting_id, status);

