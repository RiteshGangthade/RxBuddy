import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { selectTenant, clearError, logout } from '../authSlice';
import { Card, CardBody } from '../../../shared/components/ui/Card';
import { Button } from '../../../shared/components/ui/Button';
import { Alert } from '../../../shared/components/feedback/Alert';
import { Spinner } from '../../../shared/components/feedback/Spinner';
import './TenantSelectorPage.css';

export default function TenantSelectorPage() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { isAuthenticated, requiresTenantSelection, tenants, loading, error } =
    useAppSelector((state) => state.auth);

  useEffect(() => {
    if (isAuthenticated && !requiresTenantSelection) {
      navigate('/home', { replace: true });
    }
    if (!isAuthenticated && !requiresTenantSelection) {
      navigate('/login', { replace: true });
    }
  }, [isAuthenticated, requiresTenantSelection, navigate]);

  function handleSelect(tenantId: number) {
    dispatch(selectTenant({ tenantId }));
  }

  function handleLogout() {
    dispatch(logout());
    navigate('/login', { replace: true });
  }

  function getInitials(name: string): string {
    return name
      .split(' ')
      .map((w) => w[0])
      .join('')
      .toUpperCase()
      .slice(0, 2);
  }

  function formatRole(role: string): string {
    return role
      .replace(/_/g, ' ')
      .toLowerCase()
      .replace(/\b\w/g, (c) => c.toUpperCase());
  }

  return (
    <div className="tenant-selector">
      <Card className="tenant-selector__card" padding="lg" shadow="lg">
        <CardBody>
          <div className="tenant-selector__header">
            <h1 className="tenant-selector__title">Select Store</h1>
            <p className="tenant-selector__subtitle">
              Choose which store you&apos;d like to work in
            </p>
          </div>

          {error && (
            <Alert
              type="error"
              className="tenant-selector__alert"
              onClose={() => dispatch(clearError())}
            >
              {error}
            </Alert>
          )}

          {loading ? (
            <div style={{ textAlign: 'center', padding: '2rem 0' }}>
              <Spinner size="lg" />
            </div>
          ) : (
            <div className="tenant-selector__list">
              {tenants.map((tenant) => (
                <div
                  key={tenant.tenantId}
                  className="tenant-selector__item"
                  onClick={() => handleSelect(tenant.tenantId)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      handleSelect(tenant.tenantId);
                    }
                  }}
                >
                  <div className="tenant-selector__item-icon">
                    {getInitials(tenant.tenantName)}
                  </div>
                  <div className="tenant-selector__item-info">
                    <div className="tenant-selector__item-name">
                      {tenant.tenantName}
                    </div>
                    <div className="tenant-selector__item-role">
                      {formatRole(tenant.role)}
                    </div>
                  </div>
                  <div className="tenant-selector__item-arrow">
                    <svg
                      width="20"
                      height="20"
                      viewBox="0 0 20 20"
                      fill="currentColor"
                    >
                      <path
                        fillRule="evenodd"
                        d="M7.21 14.77a.75.75 0 01.02-1.06L11.168 10 7.23 6.29a.75.75 0 111.04-1.08l4.5 4.25a.75.75 0 010 1.08l-4.5 4.25a.75.75 0 01-1.06-.02z"
                        clipRule="evenodd"
                      />
                    </svg>
                  </div>
                </div>
              ))}
            </div>
          )}

          <div className="tenant-selector__footer">
            <Button variant="ghost" onClick={handleLogout}>
              Sign out
            </Button>
          </div>
        </CardBody>
      </Card>
    </div>
  );
}
