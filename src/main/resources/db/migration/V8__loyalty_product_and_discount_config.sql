-- =====================================================
-- V8: Per-product loyalty config
-- =====================================================

-- 1. Add product_id to loyalty_point_configs
ALTER TABLE loyalty_point_configs ADD COLUMN IF NOT EXISTS product_id BIGINT REFERENCES products(id);

-- Drop old unique constraint if exists
ALTER TABLE loyalty_point_configs DROP CONSTRAINT IF EXISTS loyalty_point_configs_tenant_id_category_id_key;

-- Create indexes for fast lookups
CREATE INDEX IF NOT EXISTS idx_loyalty_config_product ON loyalty_point_configs (tenant_id, product_id) WHERE product_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_loyalty_config_category ON loyalty_point_configs (tenant_id, category_id) WHERE category_id IS NOT NULL AND product_id IS NULL;

-- 2. discount_configurations table already exists from V1 schema — no changes needed
