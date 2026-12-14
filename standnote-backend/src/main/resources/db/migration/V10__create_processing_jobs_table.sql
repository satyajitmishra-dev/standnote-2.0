-- ============================================================================
-- Migration: V10__create_processing_jobs_table.sql
-- Description: Create durable PostgreSQL-backed processing_jobs table
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE processing_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL,
    meeting_id UUID NOT NULL,
    recording_session_id UUID,
    triggered_by UUID,
    job_type VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 5,
    idempotency_key VARCHAR(255) NOT NULL,
    available_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    lease_owner VARCHAR(100),
    lease_expires_at TIMESTAMPTZ,
    claim_version BIGINT NOT NULL DEFAULT 0,
    last_error_code VARCHAR(80),
    last_error_message VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_processing_jobs_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_processing_jobs_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT fk_processing_jobs_recording_session FOREIGN KEY (recording_session_id)
        REFERENCES recording_sessions (id) ON DELETE CASCADE,
    CONSTRAINT fk_processing_jobs_triggered_by FOREIGN KEY (triggered_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_processing_jobs_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT chk_processing_jobs_type CHECK (job_type IN (
        'TRANSCRIBE_AUDIO',
        'GENERATE_MEETING_SUMMARY',
        'EXTRACT_OUTCOMES',
        'FINALIZE_MEETING_PROCESSING'
    )),
    CONSTRAINT chk_processing_jobs_status CHECK (status IN (
        'PENDING',
        'PROCESSING',
        'RETRY_SCHEDULED',
        'COMPLETED',
        'FAILED',
        'CANCELLED'
    )),
    CONSTRAINT chk_processing_jobs_attempt_count CHECK (attempt_count >= 0),
    CONSTRAINT chk_processing_jobs_max_attempts CHECK (max_attempts >= 1),
    CONSTRAINT chk_processing_jobs_claim_version CHECK (claim_version >= 0)
);

-- Indexes for atomic job claiming, lease recovery, and tenant/meeting lookups
CREATE INDEX idx_processing_jobs_claimable
    ON processing_jobs (status, available_at, created_at)
    WHERE status IN ('PENDING', 'RETRY_SCHEDULED');

CREATE INDEX idx_processing_jobs_expired_lease
    ON processing_jobs (lease_expires_at)
    WHERE status = 'PROCESSING';

CREATE INDEX idx_processing_jobs_meeting_id
    ON processing_jobs (meeting_id, created_at DESC);

CREATE INDEX idx_processing_jobs_recording_id
    ON processing_jobs (recording_session_id);

CREATE INDEX idx_processing_jobs_org_id
    ON processing_jobs (organization_id);
