-- =====================================================
-- RXBuddy V2 - Seed Data
-- =====================================================

-- =====================================================
-- 1. FEATURES (system-recognized feature codes)
-- =====================================================
INSERT INTO features (code, name, module, description, is_addon) VALUES
('BILLING', 'Billing & POS', 'billing', 'Create and manage bills, POS functionality', FALSE),
('INVENTORY', 'Inventory Management', 'inventory', 'Stock tracking, batch management, movements', FALSE),
('CUSTOMERS', 'Customer Management', 'crm', 'Customer records, history', FALSE),
('CATEGORIES', 'Product Categories', 'catalog', 'Hierarchical product categorization', FALSE),
('REPORTS_BASIC', 'Basic Reports', 'reports', 'Sales summary, inventory status', FALSE),
('LOYALTY', 'Loyalty & Wallet', 'crm', 'Customer loyalty points, wallet, redemption', TRUE),
('DOCTOR_COMMISSION', 'Doctor Commissions', 'billing', 'Doctor referral tracking and commission management', TRUE),
('RETURNS', 'Returns & Credit Notes', 'billing', 'Sale returns, credit/debit notes', TRUE),
('REPORTS_ADVANCED', 'Advanced Reports', 'reports', 'Profit margins, GST reports, audit reports', TRUE),
('MULTI_STORE', 'Multi-Store', 'platform', 'Manage multiple store locations', TRUE),
('WHITE_LABEL', 'White Labeling', 'platform', 'Custom branding: logo, colors, store name', TRUE),
('DATA_EXPORT', 'Data Export', 'compliance', 'Export customer/business data (DPDPA)', TRUE),
('NOTIFICATIONS', 'In-App Notifications', 'platform', 'Low stock, expiry, payment alerts', FALSE),
('DRUG_SCHEDULE', 'Drug Schedule Tracking', 'catalog', 'Track H, H1, X drug schedules', FALSE);

-- =====================================================
-- 2. PLANS
-- =====================================================
INSERT INTO plans (name, code, price_monthly, price_yearly, max_users, max_products, max_customers, max_stores, trial_days, description) VALUES
('Free', 'FREE', 0, 0, 2, 100, 200, 1, 30, 'Free plan with basic features. Perfect for getting started.'),
('Basic', 'BASIC', 499, 4999, 3, 500, 1000, 1, 30, 'Essential features for small pharmacies.'),
('Pro', 'PRO', 999, 9999, 10, 2000, 5000, 3, 30, 'Advanced features for growing pharmacies.'),
('Enterprise', 'ENTERPRISE', 1999, 19999, 50, 10000, 25000, 10, 30, 'Full features for pharmacy chains.');

-- =====================================================
-- 3. PLAN-FEATURE MAPPING
-- =====================================================

-- Free Plan: basic billing, inventory, customers, categories, basic reports, notifications, drug schedule
INSERT INTO plan_features (plan_id, feature_id)
SELECT p.id, f.id FROM plans p, features f
WHERE p.code = 'FREE' AND f.code IN ('BILLING', 'INVENTORY', 'CUSTOMERS', 'CATEGORIES', 'REPORTS_BASIC', 'NOTIFICATIONS', 'DRUG_SCHEDULE');

-- Basic Plan: Free + returns
INSERT INTO plan_features (plan_id, feature_id)
SELECT p.id, f.id FROM plans p, features f
WHERE p.code = 'BASIC' AND f.code IN ('BILLING', 'INVENTORY', 'CUSTOMERS', 'CATEGORIES', 'REPORTS_BASIC', 'NOTIFICATIONS', 'DRUG_SCHEDULE', 'RETURNS');

-- Pro Plan: Basic + loyalty, doctor commission, advanced reports, data export
INSERT INTO plan_features (plan_id, feature_id)
SELECT p.id, f.id FROM plans p, features f
WHERE p.code = 'PRO' AND f.code IN ('BILLING', 'INVENTORY', 'CUSTOMERS', 'CATEGORIES', 'REPORTS_BASIC', 'NOTIFICATIONS', 'DRUG_SCHEDULE', 'RETURNS', 'LOYALTY', 'DOCTOR_COMMISSION', 'REPORTS_ADVANCED', 'DATA_EXPORT');

-- Enterprise Plan: all features
INSERT INTO plan_features (plan_id, feature_id)
SELECT p.id, f.id FROM plans p, features f
WHERE p.code = 'ENTERPRISE';

-- =====================================================
-- 4. SYSTEM ROLES
-- =====================================================
INSERT INTO roles (tenant_id, name, code, description, is_system_role) VALUES
(NULL, 'Super Admin', 'SUPER_ADMIN', 'Platform administrator with full system access', TRUE),
(NULL, 'Admin', 'ADMIN', 'Pharmacy owner/tenant administrator', TRUE),
(NULL, 'Pharmacist', 'PHARMACIST', 'Pharmacy staff with operational access', TRUE),
(NULL, 'Salesman', 'SALESMAN', 'Sales staff with billing access', TRUE),
(NULL, 'Doctor', 'DOCTOR', 'Referring doctor with limited access', TRUE);

-- =====================================================
-- 5. PERMISSIONS
-- =====================================================
INSERT INTO permissions (module, action, code, description) VALUES
-- Dashboard
('DASHBOARD', 'VIEW', 'DASHBOARD_VIEW', 'View dashboard'),
-- Users
('USER', 'VIEW', 'USER_VIEW', 'View users'),
('USER', 'CREATE', 'USER_CREATE', 'Create users'),
('USER', 'UPDATE', 'USER_UPDATE', 'Update users'),
('USER', 'DELETE', 'USER_DELETE', 'Delete users'),
-- Stores
('STORE', 'VIEW', 'STORE_VIEW', 'View stores'),
('STORE', 'CREATE', 'STORE_CREATE', 'Create stores'),
('STORE', 'UPDATE', 'STORE_UPDATE', 'Update stores'),
('STORE', 'DELETE', 'STORE_DELETE', 'Delete stores'),
-- Categories
('CATEGORY', 'VIEW', 'CATEGORY_VIEW', 'View categories'),
('CATEGORY', 'CREATE', 'CATEGORY_CREATE', 'Create categories'),
('CATEGORY', 'UPDATE', 'CATEGORY_UPDATE', 'Update categories'),
('CATEGORY', 'DELETE', 'CATEGORY_DELETE', 'Delete categories'),
-- Products
('PRODUCT', 'VIEW', 'PRODUCT_VIEW', 'View products'),
('PRODUCT', 'CREATE', 'PRODUCT_CREATE', 'Create products'),
('PRODUCT', 'UPDATE', 'PRODUCT_UPDATE', 'Update products'),
('PRODUCT', 'DELETE', 'PRODUCT_DELETE', 'Delete products'),
-- Stock
('STOCK', 'VIEW', 'STOCK_VIEW', 'View stock levels'),
('STOCK', 'UPDATE', 'STOCK_UPDATE', 'Update stock / adjustments'),
('STOCK', 'MOVEMENT_VIEW', 'STOCK_MOVEMENT_VIEW', 'View stock movements'),
-- Customers
('CUSTOMER', 'VIEW', 'CUSTOMER_VIEW', 'View customers'),
('CUSTOMER', 'CREATE', 'CUSTOMER_CREATE', 'Create customers'),
('CUSTOMER', 'UPDATE', 'CUSTOMER_UPDATE', 'Update customers'),
('CUSTOMER', 'DELETE', 'CUSTOMER_DELETE', 'Delete customers'),
-- Billing
('BILL', 'VIEW', 'BILL_VIEW', 'View bills'),
('BILL', 'CREATE', 'BILL_CREATE', 'Create bills'),
('BILL', 'CANCEL', 'BILL_CANCEL', 'Cancel bills'),
('BILL', 'PAYMENT', 'BILL_PAYMENT', 'Record payments'),
-- Returns
('RETURN', 'VIEW', 'RETURN_VIEW', 'View returns'),
('RETURN', 'CREATE', 'RETURN_CREATE', 'Create returns'),
('RETURN', 'APPROVE', 'RETURN_APPROVE', 'Approve/reject returns'),
-- Doctors
('DOCTOR', 'VIEW', 'DOCTOR_VIEW', 'View doctors'),
('DOCTOR', 'CREATE', 'DOCTOR_CREATE', 'Create doctors'),
('DOCTOR', 'UPDATE', 'DOCTOR_UPDATE', 'Update doctors'),
('DOCTOR', 'DELETE', 'DOCTOR_DELETE', 'Delete doctors'),
('DOCTOR', 'COMMISSION_VIEW', 'DOCTOR_COMMISSION_VIEW', 'View commissions'),
('DOCTOR', 'COMMISSION_PAY', 'DOCTOR_COMMISSION_PAY', 'Pay commissions'),
-- Loyalty/Wallet
('LOYALTY', 'VIEW', 'LOYALTY_VIEW', 'View loyalty/wallet'),
('LOYALTY', 'CONFIG', 'LOYALTY_CONFIG', 'Configure loyalty points'),
('LOYALTY', 'REDEEM', 'LOYALTY_REDEEM', 'Redeem loyalty points'),
-- Reports
('REPORT', 'SALES', 'REPORT_SALES', 'View sales reports'),
('REPORT', 'INVENTORY', 'REPORT_INVENTORY', 'View inventory reports'),
('REPORT', 'GST', 'REPORT_GST', 'View GST reports'),
('REPORT', 'PROFIT', 'REPORT_PROFIT', 'View profit reports'),
('REPORT', 'AUDIT', 'REPORT_AUDIT', 'View audit reports'),
-- Settings
('SETTINGS', 'VIEW', 'SETTINGS_VIEW', 'View settings'),
('SETTINGS', 'UPDATE', 'SETTINGS_UPDATE', 'Update settings'),
('SETTINGS', 'TAX', 'SETTINGS_TAX', 'Manage tax configuration'),
('SETTINGS', 'THEME', 'SETTINGS_THEME', 'Manage white-label theme'),
-- Notifications
('NOTIFICATION', 'VIEW', 'NOTIFICATION_VIEW', 'View notifications');

-- =====================================================
-- 6. ROLE-PERMISSION MAPPING
-- =====================================================

-- ADMIN gets all permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ADMIN';

-- PHARMACIST: dashboard, products, stock, customers, billing, returns, doctors (view), loyalty, notifications, reports (sales, inventory)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PHARMACIST' AND p.code IN (
    'DASHBOARD_VIEW',
    'CATEGORY_VIEW',
    'PRODUCT_VIEW', 'PRODUCT_CREATE', 'PRODUCT_UPDATE',
    'STOCK_VIEW', 'STOCK_UPDATE', 'STOCK_MOVEMENT_VIEW',
    'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE',
    'BILL_VIEW', 'BILL_CREATE', 'BILL_PAYMENT',
    'RETURN_VIEW', 'RETURN_CREATE',
    'DOCTOR_VIEW',
    'LOYALTY_VIEW', 'LOYALTY_REDEEM',
    'REPORT_SALES', 'REPORT_INVENTORY',
    'NOTIFICATION_VIEW'
);

-- SALESMAN: dashboard, products (view), customers, billing, loyalty (redeem), notifications
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'SALESMAN' AND p.code IN (
    'DASHBOARD_VIEW',
    'CATEGORY_VIEW',
    'PRODUCT_VIEW',
    'STOCK_VIEW',
    'CUSTOMER_VIEW', 'CUSTOMER_CREATE',
    'BILL_VIEW', 'BILL_CREATE', 'BILL_PAYMENT',
    'DOCTOR_VIEW',
    'LOYALTY_VIEW', 'LOYALTY_REDEEM',
    'NOTIFICATION_VIEW'
);

-- DOCTOR: dashboard, commission view only
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'DOCTOR' AND p.code IN (
    'DASHBOARD_VIEW',
    'DOCTOR_COMMISSION_VIEW',
    'NOTIFICATION_VIEW'
);

-- =====================================================
-- 7. SYSTEM TENANT (for super admin)
-- =====================================================
INSERT INTO tenants (name, owner_name, phone, email, encryption_key, is_active)
VALUES ('RXBuddy Platform', 'System', '0000000000', 'system@rxbuddy.com', 'c3lzdGVtLWVuY3J5cHRpb24ta2V5LTMyY2hhcnM=', TRUE);

-- =====================================================
-- 8. SUPER ADMIN USER (password: Admin@123)
-- =====================================================
INSERT INTO users (name, phone, email, password_hash, is_active)
VALUES ('Super Admin', '9999999999', 'admin@rxbuddy.com', '$2a$12$Xkpcolc3FvNkA3N79SNTlefdSyQbIL0eAf96J8dSISp.9LRQppEO.', TRUE);

-- Link super admin to system tenant
INSERT INTO user_tenants (user_id, tenant_id, role_id, is_active)
SELECT u.id, t.id, r.id, TRUE
FROM users u, tenants t, roles r
WHERE u.phone = '9999999999' AND t.phone = '0000000000' AND r.code = 'SUPER_ADMIN';
