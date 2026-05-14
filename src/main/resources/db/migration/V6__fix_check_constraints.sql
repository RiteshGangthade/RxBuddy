-- Add DRAFT to bills status check constraint
ALTER TABLE bills DROP CONSTRAINT bills_status_check;
ALTER TABLE bills ADD CONSTRAINT bills_status_check
    CHECK (status IN ('PAID', 'PARTIAL', 'UNPAID', 'CANCELLED', 'DRAFT'));

-- Add BILL_CREATED to notifications notification_type check constraint
ALTER TABLE notifications DROP CONSTRAINT notifications_notification_type_check;
ALTER TABLE notifications ADD CONSTRAINT notifications_notification_type_check
    CHECK (notification_type IN ('LOW_STOCK', 'EXPIRY_ALERT', 'PAYMENT_REMINDER', 'SUBSCRIPTION', 'SYSTEM', 'CUSTOM', 'BILL_CREATED'));
