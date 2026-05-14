import { useNavigate, useParams } from 'react-router-dom';
import { useGetTenantByIdQuery, useToggleTenantActiveMutation } from '../tenantApi';
import { useGetSubscriptionQuery } from '../../subscriptions/subscriptionApi';
import { Card, CardHeader, CardBody, Button, Badge } from '../../../../shared/components/ui';
import { Alert } from '../../../../shared/components/feedback/Alert';
import { Spinner } from '../../../../shared/components/feedback/Spinner';
import { formatDate } from '../../../../shared/utils/formatters';
import './TenantDetailPage.css';

export default function TenantDetailPage() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const tenantId = Number(id);

  const { data: tenantResponse, isLoading, error } = useGetTenantByIdQuery(tenantId);
  const { data: subResponse, isLoading: loadingSub } = useGetSubscriptionQuery(tenantId);
  const [toggleActive, { isLoading: toggling }] = useToggleTenantActiveMutation();

  const tenant = tenantResponse?.data;
  const subscription = subResponse?.data;

  const handleToggle = async () => {
    try {
      await toggleActive(tenantId).unwrap();
    } catch {
      // handled by RTK Query
    }
  };

  if (isLoading) {
    return (
      <div className="tenant-detail__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  if (error || !tenant) {
    return (
      <div className="tenant-detail">
        <Alert type="error">Failed to load tenant details.</Alert>
        <Button variant="ghost" onClick={() => navigate('/tenants')}>
          &larr; Back to Tenants
        </Button>
      </div>
    );
  }

  const subscriptionVariant =
    subscription?.status === 'ACTIVE'
      ? 'success'
      : subscription?.status === 'TRIAL'
        ? 'warning'
        : 'danger';

  return (
    <div className="tenant-detail">
      <div className="tenant-detail__header">
        <Button variant="ghost" onClick={() => navigate('/tenants')}>
          &larr; Back to Tenants
        </Button>
        <div className="tenant-detail__header-row">
          <div>
            <h1 className="tenant-detail__title">{tenant.name}</h1>
            <Badge variant={tenant.isActive ? 'success' : 'danger'}>
              {tenant.isActive ? 'Active' : 'Inactive'}
            </Badge>
          </div>
          <div className="tenant-detail__header-actions">
            <Button variant="outline" onClick={() => navigate(`/tenants/${tenantId}/edit`)}>
              Edit
            </Button>
            <Button
              variant={tenant.isActive ? 'danger' : 'secondary'}
              loading={toggling}
              onClick={handleToggle}
            >
              {tenant.isActive ? 'Deactivate' : 'Activate'}
            </Button>
          </div>
        </div>
      </div>

      <div className="tenant-detail__grid">
        <Card>
          <CardHeader>
            <h2 className="tenant-detail__card-title">General Information</h2>
          </CardHeader>
          <CardBody>
            <dl className="tenant-detail__dl">
              <div className="tenant-detail__dl-row">
                <dt>Owner</dt>
                <dd>{tenant.ownerName}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>Phone</dt>
                <dd>{tenant.phone}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>Email</dt>
                <dd>{tenant.email || '-'}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>GSTIN</dt>
                <dd>{tenant.gstin || '-'}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>Drug License</dt>
                <dd>{tenant.drugLicenseNo || '-'}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>Created</dt>
                <dd>{formatDate(tenant.createdAt)}</dd>
              </div>
            </dl>
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="tenant-detail__card-title">Address</h2>
          </CardHeader>
          <CardBody>
            <dl className="tenant-detail__dl">
              <div className="tenant-detail__dl-row">
                <dt>Address</dt>
                <dd>{tenant.addressLine || '-'}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>City</dt>
                <dd>{tenant.city || '-'}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>State</dt>
                <dd>{tenant.state || '-'}</dd>
              </div>
              <div className="tenant-detail__dl-row">
                <dt>Pincode</dt>
                <dd>{tenant.pincode || '-'}</dd>
              </div>
            </dl>
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="tenant-detail__card-title">Subscription</h2>
          </CardHeader>
          <CardBody>
            {loadingSub ? (
              <Spinner size="sm" />
            ) : subscription ? (
              <dl className="tenant-detail__dl">
                <div className="tenant-detail__dl-row">
                  <dt>Plan</dt>
                  <dd>{subscription.planName}</dd>
                </div>
                <div className="tenant-detail__dl-row">
                  <dt>Status</dt>
                  <dd>
                    <Badge variant={subscriptionVariant}>{subscription.status}</Badge>
                  </dd>
                </div>
                <div className="tenant-detail__dl-row">
                  <dt>Start Date</dt>
                  <dd>{formatDate(subscription.startDate)}</dd>
                </div>
                <div className="tenant-detail__dl-row">
                  <dt>End Date</dt>
                  <dd>{formatDate(subscription.endDate)}</dd>
                </div>
                <div className="tenant-detail__dl-row">
                  <dt>Days Remaining</dt>
                  <dd>{subscription.daysRemaining}</dd>
                </div>
              </dl>
            ) : (
              <p className="tenant-detail__no-data">No active subscription</p>
            )}
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="tenant-detail__card-title">Stats</h2>
          </CardHeader>
          <CardBody>
            <dl className="tenant-detail__dl">
              <div className="tenant-detail__dl-row">
                <dt>Stores</dt>
                <dd>{tenant.storeCount ?? 0}</dd>
              </div>
            </dl>
            <p className="tenant-detail__no-data">More stats coming soon.</p>
          </CardBody>
        </Card>
      </div>
    </div>
  );
}
