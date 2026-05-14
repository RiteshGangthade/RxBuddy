-- Add missing audit columns to tables that extend TenantBaseEntity/BaseEntity
-- These tables were defined with created_by/created_at but may be missing updated_by/updated_at

ALTER TABLE credit_debit_notes ADD COLUMN IF NOT EXISTS updated_by BIGINT;
ALTER TABLE credit_debit_notes ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE sale_returns ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE sale_returns ADD COLUMN IF NOT EXISTS deleted_by BIGINT;
