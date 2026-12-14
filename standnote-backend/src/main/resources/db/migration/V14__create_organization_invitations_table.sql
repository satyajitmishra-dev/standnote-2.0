-- ============================================================================
-- Migration: V14__create_organization_invitations_table.sql
-- Description: Create organization_invitations table for email workspace invites
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE organization_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL,
    invited_by_user_id UUID NOT NULL,
    invited_email VARCHAR(255) NOT NULL,
    invited_role VARCHAR(30) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    resend_count INT NOT NULL DEFAULT 0,
    last_sent_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ NOT NULL,
    accepted_by_user_id UUID,
    accepted_at TIMESTAMPTZ,
    declined_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_org_inv_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_org_inv_invited_by FOREIGN KEY (invited_by_user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_org_inv_accepted_by FOREIGN KEY (accepted_by_user_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_org_inv_token_hash UNIQUE (token_hash),
    CONSTRAINT chk_org_inv_role CHECK (invited_role IN ('ADMIN', 'MEMBER', 'VIEWER')),
    CONSTRAINT chk_org_inv_status CHECK (status IN (
        'PENDING',
        'ACCEPTED',
        'DECLINED',
        'EXPIRED',
        'REVOKED'
    )),
    CONSTRAINT chk_org_inv_resend_count CHECK (resend_count >= 0)
);

CREATE UNIQUE INDEX uq_pending_org_invitation_email
    ON organization_invitations (organization_id, invited_email)
    WHERE status = 'PENDING';

CREATE INDEX idx_org_inv_org_status ON organization_invitations (organization_id, status, created_at DESC);
CREATE INDEX idx_org_inv_email ON organization_invitations (invited_email);
