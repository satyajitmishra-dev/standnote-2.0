-- ============================================================================
-- Migration: V9__create_action_items_decisions_and_questions_tables.sql
-- Description: Create action_items, meeting_decisions, open_questions, and action_extraction_jobs tables
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

CREATE TABLE action_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL,
    organization_id UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    assignee_user_id UUID,
    assignee_name VARCHAR(100),
    due_date DATE,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    source_transcript_segment_id UUID,
    source_text TEXT,
    confidence_score NUMERIC(3, 2),
    is_manually_edited BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID NOT NULL,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_action_items_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT fk_action_items_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_action_items_assignee FOREIGN KEY (assignee_user_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_action_items_created_by FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_action_items_segment FOREIGN KEY (source_transcript_segment_id)
        REFERENCES transcript_segments (id) ON DELETE SET NULL,
    CONSTRAINT chk_action_items_status CHECK (status IN (
        'OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'
    )),
    CONSTRAINT chk_action_items_priority CHECK (priority IN (
        'LOW', 'MEDIUM', 'HIGH', 'URGENT'
    )),
    CONSTRAINT chk_action_items_confidence CHECK (
        confidence_score IS NULL OR (confidence_score >= 0.00 AND confidence_score <= 1.00)
    )
);

CREATE INDEX idx_action_items_meeting_id ON action_items (meeting_id);
CREATE INDEX idx_action_items_org_id ON action_items (organization_id);
CREATE INDEX idx_action_items_status ON action_items (status);
CREATE INDEX idx_action_items_priority ON action_items (priority);
CREATE INDEX idx_action_items_assignee ON action_items (assignee_user_id);
CREATE INDEX idx_action_items_due_date ON action_items (due_date);

CREATE TABLE meeting_decisions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL,
    organization_id UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    source_transcript_segment_id UUID,
    source_text TEXT,
    confidence_score NUMERIC(3, 2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_meeting_decisions_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_decisions_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_decisions_segment FOREIGN KEY (source_transcript_segment_id)
        REFERENCES transcript_segments (id) ON DELETE SET NULL,
    CONSTRAINT chk_meeting_decisions_confidence CHECK (
        confidence_score IS NULL OR (confidence_score >= 0.00 AND confidence_score <= 1.00)
    )
);

CREATE INDEX idx_meeting_decisions_meeting_id ON meeting_decisions (meeting_id);
CREATE INDEX idx_meeting_decisions_org_id ON meeting_decisions (organization_id);

CREATE TABLE open_questions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL,
    organization_id UUID NOT NULL,
    question TEXT NOT NULL,
    context TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    source_transcript_segment_id UUID,
    source_text TEXT,
    resolved_by UUID,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_open_questions_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT fk_open_questions_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_open_questions_segment FOREIGN KEY (source_transcript_segment_id)
        REFERENCES transcript_segments (id) ON DELETE SET NULL,
    CONSTRAINT fk_open_questions_resolved_by FOREIGN KEY (resolved_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_open_questions_status CHECK (status IN (
        'OPEN', 'RESOLVED'
    ))
);

CREATE INDEX idx_open_questions_meeting_id ON open_questions (meeting_id);
CREATE INDEX idx_open_questions_org_id ON open_questions (organization_id);
CREATE INDEX idx_open_questions_status ON open_questions (status);

CREATE TABLE action_extraction_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    items_extracted INT NOT NULL DEFAULT 0,
    decisions_extracted INT NOT NULL DEFAULT 0,
    questions_extracted INT NOT NULL DEFAULT 0,
    error_code VARCHAR(50),
    error_message VARCHAR(1000),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_extraction_jobs_meeting FOREIGN KEY (meeting_id)
        REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT chk_extraction_jobs_status CHECK (status IN (
        'PENDING', 'PROCESSING', 'COMPLETED', 'FAILED'
    ))
);

CREATE INDEX idx_extraction_jobs_meeting_id ON action_extraction_jobs (meeting_id);
CREATE INDEX idx_extraction_jobs_status ON action_extraction_jobs (status);

