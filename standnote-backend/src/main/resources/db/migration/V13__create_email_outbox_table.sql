-- ============================================================================
-- Migration: V13__create_email_outbox_table.sql
-- Description: Create durable PostgreSQL email outbox for Resend delivery
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE email_outbox (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email_type VARCHAR(50) NOT NULL,
    recipient_email VARCHAR(255) NOT NULL,
    template_type VARCHAR(50) NOT NULL,
    related_resource_id UUID,
    encrypted_payload TEXT,
    idempotency_key VARCHAR(255) NOT NULL,
    delivery_status VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 5,
    available_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lease_owner VARCHAR(100),
    lease_expires_at TIMESTAMPTZ,
    claim_version BIGINT NOT NULL DEFAULT 0,
    provider_email_id VARCHAR(120),
    last_error_code VARCHAR(80),
    last_error_message VARCHAR(500),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_email_outbox_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT chk_email_outbox_type CHECK (email_type IN (
        'EMAIL_VERIFICATION',
        'ORGANIZATION_INVITATION'
    )),
    CONSTRAINT chk_email_outbox_status CHECK (delivery_status IN (
        'QUEUED',
        'SENDING',
        'ACCEPTED_BY_PROVIDER',
        'RETRY_SCHEDULED',
        'FAILED',
        'CANCELLED'
    )),
    CONSTRAINT chk_email_outbox_attempt_count CHECK (attempt_count >= 0),
    CONSTRAINT chk_email_outbox_max_attempts CHECK (max_attempts >= 1),
    CONSTRAINT chk_email_outbox_claim_version CHECK (claim_version >= 0)
);

CREATE INDEX idx_email_outbox_claimable
    ON email_outbox (delivery_status, available_at, created_at)
    WHERE delivery_status IN ('QUEUED', 'RETRY_SCHEDULED');

CREATE INDEX idx_email_outbox_expired_lease
    ON email_outbox (lease_expires_at)
    WHERE delivery_status = 'SENDING';

CREATE INDEX idx_email_outbox_resource
    ON email_outbox (related_resource_id, created_at DESC);
