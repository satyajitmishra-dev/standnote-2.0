-- ============================================================================
-- Migration: V12__add_email_verification_and_challenges.sql
-- Description: Add mandatory email verification columns to users and create
--              email_verification_challenges table. Existing users are NOT
--              auto-verified.
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

ALTER TABLE users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN email_verified_at TIMESTAMPTZ;

CREATE INDEX idx_users_email_verified ON users (email_verified);

CREATE TABLE email_verification_challenges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    normalized_email VARCHAR(255) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    otp_hash VARCHAR(64) NOT NULL,
    otp_expires_at TIMESTAMPTZ NOT NULL,
    token_expires_at TIMESTAMPTZ NOT NULL,
    failed_attempt_count INT NOT NULL DEFAULT 0,
    consumed_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_email_verif_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_email_verif_token_hash UNIQUE (token_hash),
    CONSTRAINT chk_email_verif_failed_attempts CHECK (failed_attempt_count >= 0)
);

-- At most one active unconsumed/unrevoked challenge per user at a time
CREATE UNIQUE INDEX uq_active_email_verif_user
    ON email_verification_challenges (user_id)
    WHERE consumed_at IS NULL AND revoked_at IS NULL;

CREATE INDEX idx_email_verif_user_created ON email_verification_challenges (user_id, created_at DESC);
CREATE INDEX idx_email_verif_email_created ON email_verification_challenges (normalized_email, created_at DESC);
