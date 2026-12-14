-- ============================================================================
-- Migration: V4__create_meetings_table.sql
-- Description: Create meetings table for organization meeting management
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE meetings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL,
    created_by UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    meeting_url VARCHAR(1000),
    platform VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    scheduled_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_meetings_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_meetings_created_by FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_meetings_platform CHECK (platform IN ('GOOGLE_MEET', 'ZOOM', 'MICROSOFT_TEAMS', 'OTHER')),
    CONSTRAINT chk_meetings_status CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

-- Foreign key indexes
CREATE INDEX idx_meetings_organization_id ON meetings (organization_id);
CREATE INDEX idx_meetings_created_by ON meetings (created_by);

-- Single-column indexes for filtering and schedules
CREATE INDEX idx_meetings_status ON meetings (status);
CREATE INDEX idx_meetings_scheduled_at ON meetings (scheduled_at);

-- Composite indexes for tenant-scoped queries
CREATE INDEX idx_meetings_org_created_at ON meetings (organization_id, created_at DESC);
CREATE INDEX idx_meetings_org_status ON meetings (organization_id, status);
CREATE INDEX idx_meetings_org_scheduled_at ON meetings (organization_id, scheduled_at);

