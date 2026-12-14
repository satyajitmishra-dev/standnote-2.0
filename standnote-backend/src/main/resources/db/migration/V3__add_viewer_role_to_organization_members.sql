-- ============================================================================
-- Migration: V3__add_viewer_role_to_organization_members.sql
-- Description: Update organization_members check constraint to include VIEWER role
-- Database: PostgreSQL 17+ (Supabase)
-- ============================================================================

ALTER TABLE organization_members DROP CONSTRAINT chk_org_members_role;

ALTER TABLE organization_members ADD CONSTRAINT chk_org_members_role
    CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER', 'VIEWER'));

