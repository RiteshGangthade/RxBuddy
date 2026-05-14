# CLAUDE.md

This file provides guidance to Claude Code when working with code in this repository.

## Project Overview

RXBuddy V2 is a multi-tenant pharmacy store management SaaS for India.
- **Backend**: Spring Boot 3.2 (Java 17) REST API — modulith architecture (package-by-feature)
- **Frontend**: React 19 + TypeScript + Vite + RTK Query
- **Database**: PostgreSQL with Flyway migrations
- **Compliance**: DPDPA (India)

## Common Commands

### Backend (from project root)
```bash
# Start PostgreSQL (Docker)
docker-compose up -d postgres

# Run Spring Boot (requires JDK 17)
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home mvn spring-boot:run

# Or if using local PostgreSQL:
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/rxbuddy SPRING_DATASOURCE_USERNAME=rxbuddy SPRING_DATASOURCE_PASSWORD=rxbuddypassword mvn spring-boot:run

# Compile
mvn compile

# Clean compile
mvn clean compile
```

### Frontend (from `frontend/` directory)
```bash
npm install      # Install dependencies
npm run dev      # Development server
npm run build    # Production build (TypeScript check + Vite)
```

### Docker
```bash
make up-dev      # Start all services including pgAdmin
make down        # Stop services
make db-shell    # Open PostgreSQL shell
make logs-app    # View app logs
```

## Architecture

### Multi-tenancy
- Shared database with `tenant_id` column on all tenant-specific tables
- Hibernate `@Filter` auto-enabled per request via `TenantFilterAspect` (AOP)
- `TenantContext` (ThreadLocal) holds current tenant ID from JWT
- `TenantAspect` auto-sets tenant_id on entity persist

### Feature-based Plan System
- Plans contain features via `plan_features` join table
- `@RequiresFeature(FeatureCode.LOYALTY)` annotation on controllers
- `FeatureAccessAspect` checks tenant's plan before allowing access
- Features: BILLING, INVENTORY, CUSTOMERS, LOYALTY, DOCTOR_COMMISSION, RETURNS, MULTI_STORE, WHITE_LABEL, etc.

### Backend Structure (`src/main/java/com/rxbuddy/`)
Modulith — package-by-feature:
```
common/          — config, dto, entity (BaseEntity hierarchy), exception, security, multitenancy, encryption, audit, storage, util
platform/        — tenant/, plan/, subscription/, dashboard/ (SuperAdmin)
auth/            — login, signup, JWT, CustomUserDetailsService
iam/             — user/, role/ (users, roles, permissions)
store/           — multi-store management
catalog/         — product/, category/
inventory/       — stock, stock movements
billing/         — bills, bill items, payments, GST calc, PDF receipts
customer/        — encrypted customer data
doctor/          — doctors, commissions, commission payments
loyalty/         — wallet, transactions, point configs
returns/         — sale returns, credit/debit notes
tax/             — GST tax configurations
report/          — sales, inventory, GST, profit, audit reports
notification/    — in-app notifications + scheduler jobs
compliance/      — DPDPA consent, data export
configuration/   — tenant KV config, white-label themes
```

### Frontend Structure (`frontend/src/`)
Feature-based with RTK Query:
```
app/             — store, api (RTK Query base), hooks, router
shared/          — components (ui, layout, feedback, data-display, guards), hooks, types, utils, styles
features/        — auth, platform, catalog, inventory, billing, customers, doctors, loyalty, returns, reports, notifications, stores, settings
```

### Entity Hierarchy
```
BaseEntity (id, createdBy, createdAt, updatedBy, updatedAt)
  └─ TenantBaseEntity (+ tenantId, Hibernate @Filter)
       └─ TenantSoftDeleteEntity (+ deletedAt, deletedBy, @Where)
```

### API Design
- Base path: `/api/v1/`
- Super admin: `/api/v1/admin/...` (tenants, plans, subscriptions, roles, dashboard)
- Tenant-scoped: `/api/v1/...` (products, categories, stock, bills, customers, etc.)
- Response wrapper: `ApiResponse<T>` with `success`, `message`, `data`
- Pagination: `PageResponse<T>` with content, page, size, totalElements, totalPages

### Security
- JWT (HS512) with phone as subject, tenantId/storeId/role in claims
- BCrypt(12) password hashing
- Per-tenant AES-256-GCM encryption for sensitive fields (phone, email, address)
- SHA-256 hash columns for encrypted field lookups
- RBAC: 5 system roles (SUPER_ADMIN, ADMIN, PHARMACIST, SALESMAN, DOCTOR) with 50 permissions
- `@PreAuthorize("hasAuthority('BILL_CREATE')")` on endpoints

### Key Patterns
- Lombok (@Getter, @Setter, @Builder, @RequiredArgsConstructor)
- RTK Query for frontend API calls (auto caching, cache invalidation via tags)
- All timestamps in IST (Asia/Kolkata)
- Currency: INR only, BigDecimal for money
- Tax: GST with CGST/SGST split (0%, 5%, 12%, 18%, 28%)
- Bill number format: `INV/FY/SEQUENCE` (e.g., INV/2026-27/00001)

## Entity Relationships

```
Tenant (pharmacy)
├── Stores (multi-store, each with separate inventory)
├── Users (via UserTenant with role + store assignment)
├── Products → ProductPrices, ProductBatches, Stock
├── Categories (hierarchical with parent_id)
├── Customers (encrypted) → CustomerWallet → WalletTransactions
├── Doctors (tenant-scoped) → DoctorCommissions → CommissionPayments
├── Bills → BillItems, BillPayments
├── SaleReturns → SaleReturnItems, CreditDebitNotes
├── Notifications (scheduler-generated)
├── Configurations (TenantConfiguration KV, TenantTheme, TaxConfiguration)
└── Subscription → Plan → PlanFeatures → Features
```

## Important Implementation Notes

- **Stock**: Always create StockMovement when stock changes. Use `referenceType` + `referenceId` to link back to source
- **Soft Deletes**: `TenantSoftDeleteEntity` + `@Where(clause = "deleted_at IS NULL")`
- **Encrypted Fields**: customer/doctor phone, email, address — use `EncryptionService.encrypt/decrypt` with tenant's encryption key
- **Bill Creation**: stock deduction → doctor commission → loyalty points earned → wallet redemption (all in BillService.createBill)
- **Tenant filtering**: Automatic via Hibernate `@Filter` + `TenantFilterAspect` — no manual WHERE clauses needed

## Default Dev Credentials
- Super Admin: phone `9999999999`, password `Admin@123`
- PostgreSQL: user `rxbuddy`, password `rxbuddypassword`, database `rxbuddy`
