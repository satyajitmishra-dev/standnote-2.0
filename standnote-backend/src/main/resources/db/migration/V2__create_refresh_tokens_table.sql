-- ============================================================================
-- Migration: V2__create_refresh_tokens_table.sql
-- Description: Create refresh_tokens table for secure token rotation and session management
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    replaced_by UUID NULL,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_refresh_tokens_replaced_by FOREIGN KEY (replaced_by)
        REFERENCES refresh_tokens (id) ON DELETE SET NULL,
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash)
);

-- Index on user_id for lookup and revocation of user token families
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);

-- Index on expires_at for token expiry checks and scheduled purge
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);

