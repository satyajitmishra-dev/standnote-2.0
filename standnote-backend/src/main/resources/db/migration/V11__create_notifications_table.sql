-- ============================================================================
-- Migration: V11__create_notifications_table.sql
-- Description: Create database-backed in-app notifications table
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    organization_id UUID NOT NULL,
    meeting_id UUID,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    dedup_key VARCHAR(255),
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT uq_notifications_dedup_key UNIQUE (dedup_key),
    CONSTRAINT chk_notifications_type CHECK (type IN (
        'MEETING_PROCESSING_COMPLETED',
        'MEETING_PROCESSING_FAILED',
        'TRANSCRIPTION_FAILED',
        'SUMMARY_GENERATION_FAILED',
        'ACTION_ITEMS_READY'
    ))
);

CREATE INDEX idx_notifications_user_created ON notifications (user_id, created_at DESC);
CREATE INDEX idx_notifications_user_unread ON notifications (user_id, read_at) WHERE read_at IS NULL;
CREATE INDEX idx_notifications_org_id ON notifications (organization_id);
