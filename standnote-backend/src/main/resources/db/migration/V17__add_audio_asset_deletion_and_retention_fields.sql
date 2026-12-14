-- ============================================================================
-- Migration: V17__add_audio_asset_deletion_and_retention_fields.sql
-- Description: Track safe two-phase R2 deletion state and raw audio retention deadlines.
-- ============================================================================

ALTER TABLE audio_assets
    ADD COLUMN IF NOT EXISTS deletion_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS retention_expires_at TIMESTAMPTZ;

ALTER TABLE audio_assets
    ADD CONSTRAINT chk_audio_assets_deletion_status
        CHECK (deletion_status IN ('ACTIVE', 'PENDING_DELETION', 'DELETED'));

CREATE INDEX IF NOT EXISTS idx_audio_assets_deletion_status
    ON audio_assets (deletion_status)
    WHERE deletion_status = 'PENDING_DELETION';

CREATE INDEX IF NOT EXISTS idx_audio_assets_retention_expires
    ON audio_assets (retention_expires_at)
    WHERE deletion_status = 'ACTIVE' AND retention_expires_at IS NOT NULL;
