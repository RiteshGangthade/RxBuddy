-- =====================================================
-- V7: Store-level isolation & permission enhancements
-- =====================================================

-- 1. Add new permissions for store-scoped cross-store visibility
INSERT INTO permissions (module, action, code, description) VALUES
    ('BILL', 'VIEW_ALL_STORES', 'BILL_VIEW_ALL_STORES', 'View bills across all stores'),
    ('STOCK', 'VIEW_ALL_STORES', 'STOCK_VIEW_ALL_STORES', 'View stock across all stores'),
    ('RETURN', 'VIEW_ALL_STORES', 'RETURN_VIEW_ALL_STORES', 'View returns across all stores'),
    ('REPORT', 'VIEW_ALL_STORES', 'REPORT_VIEW_ALL_STORES', 'View reports across all stores'),
    ('STORE', 'TRANSFER', 'STORE_TRANSFER', 'Transfer stock between stores'),
    ('AI', 'SEARCH', 'AI_SEARCH', 'Use AI smart search'),
    ('AI', 'INSIGHTS', 'AI_INSIGHTS', 'Use AI insights');

-- 2. Assign new cross-store permissions to ADMIN role only
INSERT INTO role_permissions (role_id, permission_id)
SELECT 2, p.id FROM permissions p
WHERE p.code IN (
    'BILL_VIEW_ALL_STORES',
    'STOCK_VIEW_ALL_STORES',
    'RETURN_VIEW_ALL_STORES',
    'REPORT_VIEW_ALL_STORES',
    'STORE_TRANSFER',
    'AI_SEARCH',
    'AI_INSIGHTS'
);

-- 3. Assign AI permissions to PHARMACIST role
INSERT INTO role_permissions (role_id, permission_id)
SELECT 3, p.id FROM permissions p
WHERE p.code IN ('AI_SEARCH');

-- 4. Add login_attempts table for rate limiting
CREATE TABLE IF NOT EXISTS login_attempts (
    id BIGSERIAL PRIMARY KEY,
    phone VARCHAR(15) NOT NULL,
    attempted_at TIMESTAMP NOT NULL DEFAULT NOW(),
    success BOOLEAN NOT NULL DEFAULT FALSE,
    ip_address VARCHAR(45)
);

CREATE INDEX idx_login_attempts_phone_time ON login_attempts (phone, attempted_at);

-- 5. Add notification_type 'BILL_CANCELLED' to check constraint (future-proofing)
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_notification_type_check;
ALTER TABLE notifications ADD CONSTRAINT notifications_notification_type_check
    CHECK (notification_type IN (
        'LOW_STOCK', 'EXPIRY_ALERT', 'PAYMENT_REMINDER',
        'SUBSCRIPTION', 'SYSTEM', 'CUSTOM',
        'BILL_CREATED', 'BILL_CANCELLED', 'RETURN_CREATED'
    ));
