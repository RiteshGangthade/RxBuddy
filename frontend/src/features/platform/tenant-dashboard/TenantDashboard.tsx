import { Link } from 'react-router-dom';
import { Card, CardBody } from '../../../shared/components/ui';
import { Button } from '../../../shared/components/ui';
import { Spinner } from '../../../shared/components/feedback';
import { Alert } from '../../../shared/components/feedback';
import { useGetTodaySummaryQuery } from '../../billing/billingApi';
import { useGetStockQuery } from '../../inventory/inventoryApi';
import { formatCurrency } from '../../../shared/utils/formatters';
import './TenantDashboard.css';

export default function TenantDashboard() {
  const {
    data: summaryRes,
    isLoading: summaryLoading,
    error: summaryError,
  } = useGetTodaySummaryQuery();

  const {
    data: stockRes,
    isLoading: stockLoading,
  } = useGetStockQuery({ page: 0, size: 1, lowStockOnly: true });

  const summary = summaryRes?.data;
  const lowStockCount = stockRes?.data?.totalElements ?? 0;

  const isLoading = summaryLoading || stockLoading;

  if (isLoading) {
    return (
      <div className="tenant-dashboard__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  if (summaryError) {
    return (
      <div className="tenant-dashboard">
        <Alert type="error">Failed to load dashboard data. Please try again.</Alert>
      </div>
    );
  }

  return (
    <div className="tenant-dashboard">
      <div className="tenant-dashboard__header">
        <h1 className="tenant-dashboard__title">Dashboard</h1>
      </div>

      {/* Stat Cards */}
      <div className="tenant-dashboard__stats stagger-children">
        <Card className="tenant-dashboard__stat-card tenant-dashboard__stat-card--sales">
          <CardBody>
            <div className="tenant-dashboard__stat-label">Today's Sales</div>
            <div className="tenant-dashboard__stat-value">
              {formatCurrency(summary?.totalSales ?? 0)}
            </div>
          </CardBody>
        </Card>

        <Card className="tenant-dashboard__stat-card tenant-dashboard__stat-card--bills">
          <CardBody>
            <div className="tenant-dashboard__stat-label">Today's Bills</div>
            <div className="tenant-dashboard__stat-value">
              {summary?.totalBills ?? 0}
            </div>
          </CardBody>
        </Card>

        <Card className="tenant-dashboard__stat-card tenant-dashboard__stat-card--stock">
          <CardBody>
            <div className="tenant-dashboard__stat-label">Low Stock Items</div>
            <div className="tenant-dashboard__stat-value tenant-dashboard__stat-value--warning">
              {lowStockCount}
            </div>
          </CardBody>
        </Card>

        <Card className="tenant-dashboard__stat-card tenant-dashboard__stat-card--notifications">
          <CardBody>
            <div className="tenant-dashboard__stat-label">Unread Notifications</div>
            <div className="tenant-dashboard__stat-value">0</div>
          </CardBody>
        </Card>
      </div>

      {/* Quick Actions */}
      <Card className="tenant-dashboard__quick-actions">
        <CardBody>
          <h2 className="tenant-dashboard__section-title">Quick Actions</h2>
          <div className="tenant-dashboard__actions-grid">
            <Link to="/billing/pos">
              <Button variant="primary" size="lg">New Bill</Button>
            </Link>
            <Link to="/products/new">
              <Button variant="secondary" size="lg">Add Product</Button>
            </Link>
            <Link to="/reports">
              <Button variant="outline" size="lg">View Reports</Button>
            </Link>
          </div>
        </CardBody>
      </Card>

      {/* Recent Bills Placeholder */}
      <Card className="tenant-dashboard__recent-bills">
        <CardBody>
          <div className="tenant-dashboard__recent-header">
            <h2 className="tenant-dashboard__section-title">Recent Bills</h2>
            <Link to="/billing">
              <Button variant="ghost" size="sm">View All Bills</Button>
            </Link>
          </div>
          <div className="tenant-dashboard__recent-placeholder">
            <p>Your recent billing activity will appear here.</p>
          </div>
        </CardBody>
      </Card>
    </div>
  );
}
