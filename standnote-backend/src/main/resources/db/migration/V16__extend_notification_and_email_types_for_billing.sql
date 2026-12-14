-- ============================================================================
-- Migration: V16__extend_notification_and_email_types_for_billing.sql
-- Description: Allow billing & storage warning types in notifications and email_outbox.
-- ============================================================================

ALTER TABLE notifications
    DROP CONSTRAINT IF EXISTS chk_notifications_type;

ALTER TABLE notifications
    ADD CONSTRAINT chk_notifications_type CHECK (type IN (
        'MEETING_PROCESSING_COMPLETED',
        'MEETING_PROCESSING_FAILED',
        'TRANSCRIPTION_FAILED',
        'SUMMARY_GENERATION_FAILED',
        'ACTION_ITEMS_READY',
        'SUBSCRIPTION_ACTIVATED',
        'PAYMENT_SUCCEEDED',
        'PAYMENT_FAILED',
        'SUBSCRIPTION_CANCELLED',
        'SUBSCRIPTION_EXPIRED',
        'STORAGE_WARNING'
    ));

ALTER TABLE email_outbox
    DROP CONSTRAINT IF EXISTS chk_email_outbox_type;

ALTER TABLE email_outbox
    ADD CONSTRAINT chk_email_outbox_type CHECK (email_type IN (
        'EMAIL_VERIFICATION',
        'ORGANIZATION_INVITATION',
        'BILLING_SUBSCRIPTION_ACTIVATED',
        'BILLING_PAYMENT_SUCCESS',
        'BILLING_PAYMENT_FAILED',
        'BILLING_SUBSCRIPTION_CANCELLED',
        'BILLING_SUBSCRIPTION_EXPIRED',
        'BILLING_STORAGE_WARNING'
    ));
