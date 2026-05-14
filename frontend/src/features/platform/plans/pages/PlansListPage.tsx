import { useNavigate } from 'react-router-dom';
import { useGetPlansQuery, useTogglePlanActiveMutation } from '../planApi';
import type { Plan } from '../planApi';
import { Card, CardHeader, CardBody, Button, Badge } from '../../../../shared/components/ui';
import { Alert } from '../../../../shared/components/feedback/Alert';
import { Spinner } from '../../../../shared/components/feedback/Spinner';
import { EmptyState } from '../../../../shared/components/data-display';
import { formatCurrency } from '../../../../shared/utils/formatters';
import './PlansListPage.css';

function PlanCard({ plan, onToggle, toggling }: { plan: Plan; onToggle: (id: number) => void; toggling: boolean }) {
  const navigate = useNavigate();

  return (
    <Card className="plan-card" shadow="md">
      <CardHeader className="plan-card__header">
        <div className="plan-card__header-top">
          <h3 className="plan-card__name">{plan.name}</h3>
          <Badge variant={plan.isActive ? 'success' : 'danger'}>
            {plan.isActive ? 'Active' : 'Inactive'}
          </Badge>
        </div>
        <span className="plan-card__code">{plan.code}</span>
      </CardHeader>
      <CardBody>
        <div className="plan-card__pricing">
          <div className="plan-card__price">
            <span className="plan-card__price-amount">{formatCurrency(plan.priceMonthly)}</span>
            <span className="plan-card__price-period">/month</span>
          </div>
          <div className="plan-card__price plan-card__price--yearly">
            <span className="plan-card__price-amount">{formatCurrency(plan.priceYearly)}</span>
            <span className="plan-card__price-period">/year</span>
          </div>
        </div>

        {plan.description && (
          <p className="plan-card__description">{plan.description}</p>
        )}

        <div className="plan-card__limits">
          <h4 className="plan-card__limits-title">Limits</h4>
          <div className="plan-card__limits-grid">
            <div className="plan-card__limit">
              <span className="plan-card__limit-value">{plan.maxUsers}</span>
              <span className="plan-card__limit-label">Users</span>
            </div>
            <div className="plan-card__limit">
              <span className="plan-card__limit-value">{plan.maxProducts}</span>
              <span className="plan-card__limit-label">Products</span>
            </div>
            <div className="plan-card__limit">
              <span className="plan-card__limit-value">{plan.maxCustomers}</span>
              <span className="plan-card__limit-label">Customers</span>
            </div>
            <div className="plan-card__limit">
              <span className="plan-card__limit-value">{plan.maxStores}</span>
              <span className="plan-card__limit-label">Stores</span>
            </div>
          </div>
        </div>

        {plan.features.length > 0 && (
          <div className="plan-card__features">
            <h4 className="plan-card__features-title">Features</h4>
            <div className="plan-card__features-list">
              {plan.features.map((feature) => (
                <Badge key={feature.code} variant={feature.isAddon ? 'warning' : 'primary'}>
                  {feature.name}
                </Badge>
              ))}
            </div>
          </div>
        )}

        {plan.trialDays > 0 && (
          <p className="plan-card__trial">{plan.trialDays}-day free trial</p>
        )}

        <div className="plan-card__actions">
          <Button variant="outline" size="sm" onClick={() => navigate(`/plans/${plan.id}/edit`)}>
            Edit
          </Button>
          <Button
            variant={plan.isActive ? 'danger' : 'secondary'}
            size="sm"
            loading={toggling}
            onClick={() => onToggle(plan.id)}
          >
            {plan.isActive ? 'Deactivate' : 'Activate'}
          </Button>
        </div>
      </CardBody>
    </Card>
  );
}

export default function PlansListPage() {
  const navigate = useNavigate();
  const { data: response, isLoading, error } = useGetPlansQuery();
  const [toggleActive, { isLoading: toggling }] = useTogglePlanActiveMutation();

  const plans = response?.data ?? [];

  const handleToggle = async (id: number) => {
    try {
      await toggleActive(id).unwrap();
    } catch {
      // handled by RTK Query
    }
  };

  return (
    <div className="plans-list">
      <div className="plans-list__header">
        <h1 className="plans-list__title">Plans</h1>
        <Button onClick={() => navigate('/plans/new')}>Add Plan</Button>
      </div>

      {error && (
        <Alert type="error">Failed to load plans. Please try again.</Alert>
      )}

      {isLoading ? (
        <div className="plans-list__loading">
          <Spinner size="lg" />
        </div>
      ) : plans.length === 0 ? (
        <EmptyState
          title="No plans yet"
          description="Create your first subscription plan to get started."
          action={<Button onClick={() => navigate('/plans/new')}>Create Plan</Button>}
        />
      ) : (
        <div className="plans-list__grid">
          {plans.map((plan) => (
            <PlanCard key={plan.id} plan={plan} onToggle={handleToggle} toggling={toggling} />
          ))}
        </div>
      )}
    </div>
  );
}
