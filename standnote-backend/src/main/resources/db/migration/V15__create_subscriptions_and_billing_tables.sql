-- ============================================================================
-- Migration: V15__create_subscriptions_and_billing_tables.sql
-- Description: Create subscription plans, account-level subscriptions,
--              usage tracking, upload reservations, billing payments,
--              and Razorpay webhook idempotency tables.
-- ============================================================================

-- 1. Add billing_user_id to organizations and backfill from OWNER membership
ALTER TABLE organizations
    ADD COLUMN IF NOT EXISTS billing_user_id UUID;

UPDATE organizations o
SET billing_user_id = (
    SELECT om.user_id
    FROM organization_members om
    WHERE om.organization_id = o.id
      AND om.role = 'OWNER'
    ORDER BY om.created_at ASC
    LIMIT 1
)
WHERE o.billing_user_id IS NULL;

ALTER TABLE organizations
    ADD CONSTRAINT fk_organizations_billing_user
        FOREIGN KEY (billing_user_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_organizations_billing_user
    ON organizations (billing_user_id);

-- 2. Subscription Plans (authoritative plan definitions)
CREATE TABLE subscription_plans (
    code VARCHAR(30) PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    tagline VARCHAR(255) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    regular_price_monthly_paise BIGINT NOT NULL DEFAULT 0,
    price_monthly_paise BIGINT NOT NULL DEFAULT 0,
    price_yearly_paise BIGINT NOT NULL DEFAULT 0,
    offer_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    offer_label VARCHAR(80),
    offer_expires_at TIMESTAMPTZ,
    max_upload_bytes BIGINT NOT NULL,
    storage_limit_bytes BIGINT NOT NULL,
    monthly_transcription_minutes INT NOT NULL,
    monthly_meeting_limit INT NOT NULL,
    max_meeting_duration_minutes INT NOT NULL,
    max_workspaces INT NOT NULL,
    max_members INT NOT NULL,
    retention_days INT NOT NULL,
    autopay_supported BOOLEAN NOT NULL DEFAULT FALSE,
    priority_processing BOOLEAN NOT NULL DEFAULT FALSE,
    advanced_analytics BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO subscription_plans (
    code, name, tagline, currency,
    regular_price_monthly_paise, price_monthly_paise, price_yearly_paise,
    offer_enabled, offer_label,
    max_upload_bytes, storage_limit_bytes,
    monthly_transcription_minutes, monthly_meeting_limit, max_meeting_duration_minutes,
    max_workspaces, max_members, retention_days,
    autopay_supported, priority_processing, advanced_analytics, active
) VALUES
(
    'SPARK', 'Spark', 'Free forever for individual builders and solo researchers.', 'INR',
    0, 0, 0,
    FALSE, NULL,
    100000000, 1000000000,
    60, 10, 60,
    1, 3, 7,
    FALSE, FALSE, FALSE, TRUE
),
(
    'FLOW', 'Flow', 'Special Launch Offer for growing product and engineering teams.', 'INR',
    49900, 4900, 499000,
    TRUE, '90% OFF Launch Offer',
    599000000, 15000000000,
    300, 50, 180,
    3, 10, 90,
    TRUE, FALSE, TRUE, TRUE
),
(
    'SUMMIT', 'Summit', 'High-capacity AI intelligence and priority processing at scale.', 'INR',
    149900, 149900, 1499000,
    FALSE, NULL,
    5000000000, 100000000000,
    1200, 150, 480,
    10, 50, 365,
    TRUE, TRUE, TRUE, TRUE
);

-- 3. Account-level Subscriptions
CREATE TABLE subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    plan_code VARCHAR(30) NOT NULL,
    status VARCHAR(35) NOT NULL,
    billing_cycle VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    agreed_amount_paise BIGINT NOT NULL DEFAULT 0,
    regular_amount_paise BIGINT NOT NULL DEFAULT 0,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    is_promotional BOOLEAN NOT NULL DEFAULT FALSE,
    provider VARCHAR(30) NOT NULL DEFAULT 'NONE',
    provider_subscription_id VARCHAR(120),
    provider_plan_id VARCHAR(120),
    autopay_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    current_period_start TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    current_period_end TIMESTAMPTZ NOT NULL,
    next_billing_at TIMESTAMPTZ,
    cancel_at_period_end BOOLEAN NOT NULL DEFAULT FALSE,
    cancelled_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_subscriptions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_subscriptions_plan FOREIGN KEY (plan_code) REFERENCES subscription_plans (code),
    CONSTRAINT uq_subscriptions_provider_id UNIQUE (provider_subscription_id),
    CONSTRAINT chk_subscriptions_status CHECK (status IN (
        'FREE', 'PENDING_PAYMENT', 'PENDING_AUTHORIZATION', 'ACTIVE',
        'PAST_DUE', 'CANCEL_AT_PERIOD_END', 'EXPIRED', 'CANCELLED', 'FAILED'
    )),
    CONSTRAINT chk_subscriptions_cycle CHECK (billing_cycle IN ('MONTHLY', 'YEARLY')),
    CONSTRAINT chk_subscriptions_amounts CHECK (agreed_amount_paise >= 0 AND regular_amount_paise >= 0)
);

CREATE UNIQUE INDEX uq_subscriptions_one_current_per_user
    ON subscriptions (user_id)
    WHERE status IN ('FREE', 'ACTIVE', 'PAST_DUE', 'CANCEL_AT_PERIOD_END');

CREATE INDEX idx_subscriptions_user_created ON subscriptions (user_id, created_at DESC);
CREATE INDEX idx_subscriptions_status_period ON subscriptions (status, current_period_end);

-- 4. Subscription Usage (per billing account)
CREATE TABLE subscription_usage (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE,
    subscription_id UUID,
    period_start TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    period_end TIMESTAMPTZ NOT NULL,
    used_storage_bytes BIGINT NOT NULL DEFAULT 0,
    reserved_storage_bytes BIGINT NOT NULL DEFAULT 0,
    used_transcription_seconds BIGINT NOT NULL DEFAULT 0,
    reserved_transcription_seconds BIGINT NOT NULL DEFAULT 0,
    meetings_processed_count INT NOT NULL DEFAULT 0,
    last_reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_usage_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_usage_subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions (id) ON DELETE SET NULL,
    CONSTRAINT chk_usage_non_negative CHECK (
        used_storage_bytes >= 0
        AND reserved_storage_bytes >= 0
        AND used_transcription_seconds >= 0
        AND reserved_transcription_seconds >= 0
        AND meetings_processed_count >= 0
    )
);

-- 5. Atomic Upload Storage Reservations
CREATE TABLE upload_reservations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    billing_user_id UUID NOT NULL,
    organization_id UUID NOT NULL,
    recording_session_id UUID NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL,
    object_key VARCHAR(1024) NOT NULL,
    provider_upload_id VARCHAR(255),
    upload_mode VARCHAR(30) NOT NULL DEFAULT 'DIRECT_MULTIPART',
    requested_bytes BIGINT NOT NULL,
    confirmed_bytes BIGINT,
    status VARCHAR(30) NOT NULL DEFAULT 'RESERVED',
    expires_at TIMESTAMPTZ NOT NULL,
    confirmed_at TIMESTAMPTZ,
    released_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_upload_res_user FOREIGN KEY (billing_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_upload_res_org FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_upload_res_recording FOREIGN KEY (recording_session_id) REFERENCES recording_sessions (id) ON DELETE CASCADE,
    CONSTRAINT uq_upload_res_idempotency UNIQUE (idempotency_key),
    CONSTRAINT chk_upload_res_bytes CHECK (requested_bytes > 0),
    CONSTRAINT chk_upload_res_status CHECK (status IN (
        'RESERVED', 'UPLOADING', 'CONFIRMED', 'RELEASED', 'EXPIRED', 'ABORTED'
    ))
);

CREATE INDEX idx_upload_res_active ON upload_reservations (billing_user_id, status)
    WHERE status IN ('RESERVED', 'UPLOADING');
CREATE INDEX idx_upload_res_expired ON upload_reservations (expires_at)
    WHERE status IN ('RESERVED', 'UPLOADING');
CREATE INDEX idx_upload_res_recording ON upload_reservations (recording_session_id);

-- 6. Billing Payments
CREATE TABLE billing_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    subscription_id UUID,
    plan_code VARCHAR(30) NOT NULL,
    billing_cycle VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    amount_paise BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    status VARCHAR(30) NOT NULL,
    provider VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    provider_payment_id VARCHAR(120),
    provider_subscription_id VARCHAR(120),
    provider_invoice_id VARCHAR(120),
    payment_method VARCHAR(50),
    failure_reason VARCHAR(500),
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions (id) ON DELETE SET NULL,
    CONSTRAINT uq_payments_provider_payment_id UNIQUE (provider_payment_id),
    CONSTRAINT chk_payments_amount CHECK (amount_paise >= 0),
    CONSTRAINT chk_payments_status CHECK (status IN (
        'CREATED', 'AUTHORIZED', 'CAPTURED', 'FAILED', 'REFUNDED'
    ))
);

CREATE INDEX idx_billing_payments_user_created ON billing_payments (user_id, created_at DESC);
CREATE INDEX idx_billing_payments_sub ON billing_payments (subscription_id);

-- 7. Razorpay Webhook Events (Idempotency & Audit)
CREATE TABLE billing_webhook_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    event_id VARCHAR(180) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    payload_json TEXT NOT NULL,
    processing_status VARCHAR(30) NOT NULL DEFAULT 'RECEIVED',
    error_message VARCHAR(500),
    processed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_webhook_provider_event_id UNIQUE (event_id),
    CONSTRAINT chk_webhook_status CHECK (processing_status IN (
        'RECEIVED', 'PROCESSED', 'FAILED', 'IGNORED'
    ))
);

-- 8. Backfill existing users with default SPARK subscription & usage record
INSERT INTO subscriptions (
    user_id, plan_code, status, billing_cycle,
    agreed_amount_paise, regular_amount_paise, currency, is_promotional,
    provider, autopay_enabled, current_period_start, current_period_end
)
SELECT
    u.id, 'SPARK', 'FREE', 'MONTHLY',
    0, 0, 'INR', FALSE,
    'NONE', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '30 days'
FROM users u
WHERE NOT EXISTS (
    SELECT 1 FROM subscriptions s
    WHERE s.user_id = u.id
      AND s.status IN ('FREE', 'ACTIVE', 'PAST_DUE', 'CANCEL_AT_PERIOD_END')
);

INSERT INTO subscription_usage (
    user_id, subscription_id, period_start, period_end,
    used_storage_bytes, reserved_storage_bytes,
    used_transcription_seconds, reserved_transcription_seconds, meetings_processed_count
)
SELECT
    s.user_id, s.id, s.current_period_start, s.current_period_end,
    COALESCE((
        SELECT SUM(aa.file_size_bytes)
        FROM audio_assets aa
        JOIN recording_sessions rs ON rs.id = aa.recording_session_id
        JOIN organizations o ON o.id = rs.organization_id
        WHERE o.billing_user_id = s.user_id
    ), 0),
    0, 0, 0, 0
FROM subscriptions s
WHERE s.status IN ('FREE', 'ACTIVE', 'PAST_DUE', 'CANCEL_AT_PERIOD_END')
  AND NOT EXISTS (
    SELECT 1 FROM subscription_usage su WHERE su.user_id = s.user_id
  );
