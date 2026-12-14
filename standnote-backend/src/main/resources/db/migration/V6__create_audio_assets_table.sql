-- ============================================================================
-- Migration: V6__create_audio_assets_table.sql
-- Description: Create audio_assets table for recording session object storage
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE audio_assets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recording_session_id UUID NOT NULL,
    storage_provider VARCHAR(50) NOT NULL DEFAULT 'CLOUDFLARE_R2',
    bucket_name VARCHAR(100) NOT NULL,
    object_key VARCHAR(1024) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audio_assets_recording_session FOREIGN KEY (recording_session_id)
        REFERENCES recording_sessions (id) ON DELETE CASCADE,
    CONSTRAINT uk_audio_assets_recording_session UNIQUE (recording_session_id),
    CONSTRAINT uk_audio_assets_object_key UNIQUE (object_key),
    CONSTRAINT chk_audio_assets_file_size CHECK (file_size_bytes > 0)
);

-- Indexes
CREATE INDEX idx_audio_assets_recording_session_id ON audio_assets (recording_session_id);
CREATE INDEX idx_audio_assets_checksum_sha256 ON audio_assets (checksum_sha256);

