import React, { Suspense } from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { ProtectedRoute } from '../shared/components/guards/ProtectedRoute';
import { MainLayout } from '../shared/components/layout/MainLayout';
import { useAppSelector } from './hooks';
import { Spinner } from '../shared/components/feedback/Spinner';
import './router.css';

/* ── Placeholder for lazy-loaded pages ── */

function PlaceholderPage({ name }: { name: string }) {
  return (
    <div className="placeholder-page">
      <h1 className="placeholder-page__title">Coming Soon</h1>
      <p className="placeholder-page__subtitle">{name}</p>
    </div>
  );
}

function SuspenseFallback() {
  return (
    <div className="router-loading">
      <Spinner size="lg" />
    </div>
  );
}

/* ── Lazy page components ── */

const LoginPage = React.lazy(
  () => import('../features/auth/pages/LoginPage')
);
const SignupPage = React.lazy(
  () => import('../features/auth/pages/SignupPage')
);
const TenantSelectorPage = React.lazy(
  () => import('../features/auth/pages/TenantSelectorPage')
);

// Super Admin pages
const PlatformDashboard = React.lazy(
  () => import('../features/platform/dashboard/PlatformDashboard')
);
const TenantsListPage = React.lazy(
  () => import('../features/platform/tenants/pages/TenantsListPage')
);
const TenantFormPage = React.lazy(
  () => import('../features/platform/tenants/pages/TenantFormPage')
);
const TenantDetailPage = React.lazy(
  () => import('../features/platform/tenants/pages/TenantDetailPage')
);
const PlansListPage = React.lazy(
  () => import('../features/platform/plans/pages/PlansListPage')
);
const PlanFormPage = React.lazy(
  () => import('../features/platform/plans/pages/PlanFormPage')
);
const SubscriptionsPage = React.lazy(() =>
  Promise.resolve({ default: () => <PlaceholderPage name="Subscriptions" /> })
);
const RolesPage = React.lazy(() =>
  Promise.resolve({ default: () => <PlaceholderPage name="Roles" /> })
);

// Tenant pages — real implementations
const TenantDashboard = React.lazy(
  () => import('../features/platform/tenant-dashboard/TenantDashboard')
);
const ProductListPage = React.lazy(
  () => import('../features/catalog/products/pages/ProductListPage')
);
const ProductFormPage = React.lazy(
  () => import('../features/catalog/products/pages/ProductFormPage')
);
const CategoryListPage = React.lazy(
  () => import('../features/catalog/categories/pages/CategoryListPage')
);
const InventoryPageReal = React.lazy(
  () => import('../features/inventory/pages/InventoryPage')
);
const BillListPage = React.lazy(
  () => import('../features/billing/pages/BillListPage')
);
const POSPage = React.lazy(
  () => import('../features/billing/pages/POSPage')
);
const BillDetailPage = React.lazy(
  () => import('../features/billing/pages/BillDetailPage')
);

// Customers
const CustomerListPage = React.lazy(
  () => import('../features/customers/pages/CustomerListPage')
);
const CustomerFormPage = React.lazy(
  () => import('../features/customers/pages/CustomerFormPage')
);
const CustomerWalletPage = React.lazy(
  () => import('../features/customers/pages/CustomerWalletPage')
);

// Doctors
const DoctorListPage = React.lazy(
  () => import('../features/doctors/pages/DoctorListPage')
);
const DoctorFormPage = React.lazy(
  () => import('../features/doctors/pages/DoctorFormPage')
);
const DoctorCommissionsPage = React.lazy(
  () => import('../features/doctors/pages/DoctorCommissionsPage')
);
const DoctorWalletPage = React.lazy(
  () => import('../features/doctors/pages/DoctorWalletPage')
);

// Loyalty
const LoyaltyPage = React.lazy(
  () => import('../features/loyalty/pages/LoyaltyPage')
);

// Returns
const ReturnListPage = React.lazy(
  () => import('../features/returns/pages/ReturnListPage')
);
const ReturnFormPage = React.lazy(
  () => import('../features/returns/pages/ReturnFormPage')
);
const CreditNotesPage = React.lazy(
  () => import('../features/returns/pages/CreditNotesPage')
);

// Reports
const ReportsPage = React.lazy(
  () => import('../features/reports/pages/ReportsPage')
);

// Notifications
const NotificationsPage = React.lazy(
  () => import('../features/notifications/pages/NotificationsPage')
);

// Stores
const StoresPage = React.lazy(
  () => import('../features/stores/pages/StoresPage')
);

// Settings
const SettingsPage = React.lazy(
  () => import('../features/settings/pages/SettingsPage')
);
const BulkImportPage = React.lazy(
  () => import('../features/settings/pages/BulkImportPage')
);

/* ── Root redirect based on role ── */

function RootRedirect() {
  const { isAuthenticated, user, requiresTenantSelection } = useAppSelector(
    (state) => state.auth
  );

  if (!isAuthenticated && !requiresTenantSelection)
    return <Navigate to="/login" replace />;
  if (requiresTenantSelection)
    return <Navigate to="/select-tenant" replace />;
  if (user?.role === 'SUPER_ADMIN') return <Navigate to="/dashboard" replace />;
  return <Navigate to="/home" replace />;
}

/* ── App Router ── */

export function AppRouter() {
  return (
    <Suspense fallback={<SuspenseFallback />}>
      <Routes>
        {/* Root */}
        <Route path="/" element={<RootRedirect />} />

        {/* Public routes */}
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />
        <Route path="/select-tenant" element={<TenantSelectorPage />} />

        {/* Protected routes with MainLayout */}
        <Route
          element={
            <ProtectedRoute>
              <MainLayout />
            </ProtectedRoute>
          }
        >
          {/* Super Admin routes */}
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <PlatformDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/tenants"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <TenantsListPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/tenants/new"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <TenantFormPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/tenants/:id"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <TenantDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/tenants/:id/edit"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <TenantFormPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/plans"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <PlansListPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/plans/new"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <PlanFormPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/plans/:id/edit"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <PlanFormPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/subscriptions"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <SubscriptionsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/roles"
            element={
              <ProtectedRoute requiredRole="SUPER_ADMIN">
                <RolesPage />
              </ProtectedRoute>
            }
          />

          {/* Tenant routes */}
          <Route path="/home" element={<TenantDashboard />} />
          <Route path="/products" element={<ProductListPage />} />
          <Route path="/products/new" element={<ProductFormPage />} />
          <Route path="/products/:id/edit" element={<ProductFormPage />} />
          <Route path="/categories" element={<CategoryListPage />} />
          <Route path="/inventory" element={<InventoryPageReal />} />
          <Route path="/billing" element={<BillListPage />} />
          <Route path="/billing/pos" element={<POSPage />} />
          <Route path="/billing/:id" element={<BillDetailPage />} />

          {/* Customers */}
          <Route path="/customers" element={<CustomerListPage />} />
          <Route path="/customers/new" element={<CustomerFormPage />} />
          <Route path="/customers/:id/edit" element={<CustomerFormPage />} />
          <Route path="/customers/:id/wallet" element={<CustomerWalletPage />} />

          {/* Doctors */}
          <Route path="/doctors" element={<DoctorListPage />} />
          <Route path="/doctors/new" element={<DoctorFormPage />} />
          <Route path="/doctors/:id/edit" element={<DoctorFormPage />} />
          <Route path="/doctors/:id/commissions" element={<DoctorCommissionsPage />} />
          <Route path="/doctors/:id/wallet" element={<DoctorWalletPage />} />

          {/* Loyalty */}
          <Route path="/loyalty" element={<LoyaltyPage />} />

          {/* Returns */}
          <Route path="/returns" element={<ReturnListPage />} />
          <Route path="/returns/new" element={<ReturnFormPage />} />
          <Route path="/credit-notes" element={<CreditNotesPage />} />

          {/* Reports */}
          <Route path="/reports" element={<ReportsPage />} />

          {/* Notifications */}
          <Route path="/notifications" element={<NotificationsPage />} />

          {/* Stores */}
          <Route path="/stores" element={<StoresPage />} />

          {/* Settings */}
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="/bulk-import" element={<BulkImportPage />} />
        </Route>

        {/* Catch-all */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  );
}
