-- Add deleted_by column to all tables that use soft delete but were missing it
ALTER TABLE categories ADD COLUMN IF NOT EXISTS deleted_by BIGINT;
ALTER TABLE products ADD COLUMN IF NOT EXISTS deleted_by BIGINT;
ALTER TABLE customers ADD COLUMN IF NOT EXISTS deleted_by BIGINT;
ALTER TABLE doctors ADD COLUMN IF NOT EXISTS deleted_by BIGINT;
