-- ============================================================================
-- Migration: V18__extend_email_outbox_types_for_welcome_and_notes.sql
-- Description: Allow WELCOME and MEETING_NOTES_READY email types in email_outbox.
-- ============================================================================

ALTER TABLE email_outbox
    DROP CONSTRAINT IF EXISTS chk_email_outbox_type;

ALTER TABLE email_outbox
    ADD CONSTRAINT chk_email_outbox_type CHECK (email_type IN (
        'EMAIL_VERIFICATION',
        'WELCOME',
        'ORGANIZATION_INVITATION',
        'BILLING_SUBSCRIPTION_ACTIVATED',
        'BILLING_PAYMENT_SUCCESS',
        'BILLING_PAYMENT_FAILED',
        'BILLING_SUBSCRIPTION_CANCELLED',
        'BILLING_SUBSCRIPTION_EXPIRED',
        'BILLING_STORAGE_WARNING',
        'MEETING_NOTES_READY'
    ));
