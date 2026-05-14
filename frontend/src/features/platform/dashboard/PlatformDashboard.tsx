import { useGetDashboardStatsQuery } from './platformApi';
import { Card, CardBody } from '../../../shared/components/ui';
import { Alert } from '../../../shared/components/feedback/Alert';
import { Spinner } from '../../../shared/components/feedback/Spinner';
import './PlatformDashboard.css';

interface StatCardProps {
  icon: string;
  label: string;
  value: number;
  color: string;
}

function StatCard({ icon, label, value, color }: StatCardProps) {
  return (
    <Card className="stat-card" shadow="md">
      <CardBody>
        <div className="stat-card__inner">
          <div className={`stat-card__icon stat-card__icon--${color}`}>
            <span>{icon}</span>
          </div>
          <div className="stat-card__info">
            <span className="stat-card__value">{value.toLocaleString('en-IN')}</span>
            <span className="stat-card__label">{label}</span>
          </div>
        </div>
      </CardBody>
    </Card>
  );
}

export default function PlatformDashboard() {
  const { data: response, isLoading, error } = useGetDashboardStatsQuery();

  if (isLoading) {
    return (
      <div className="platform-dashboard__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="platform-dashboard">
        <Alert type="error">Failed to load dashboard stats. Please try again later.</Alert>
      </div>
    );
  }

  const stats = response?.data;

  return (
    <div className="platform-dashboard">
      <div className="platform-dashboard__header">
        <h1 className="platform-dashboard__title">Platform Dashboard</h1>
        <p className="platform-dashboard__subtitle">
          Overview of your RXBuddy platform
        </p>
      </div>

      <div className="platform-dashboard__grid stagger-children">
        <StatCard
          icon="B"
          label="Total Tenants"
          value={stats?.totalTenants ?? 0}
          color="primary"
        />
        <StatCard
          icon="A"
          label="Active Tenants"
          value={stats?.activeTenants ?? 0}
          color="success"
        />
        <StatCard
          icon="U"
          label="Total Users"
          value={stats?.totalUsers ?? 0}
          color="info"
        />
        <StatCard
          icon="S"
          label="Active Subscriptions"
          value={stats?.activeSubscriptions ?? 0}
          color="warning"
        />
      </div>
    </div>
  );
}
