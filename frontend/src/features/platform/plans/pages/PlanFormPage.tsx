import { useState, useEffect, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  useGetPlanByIdQuery,
  useCreatePlanMutation,
  useUpdatePlanMutation,
  useGetFeaturesQuery,
} from '../planApi';
import { Card, CardHeader, CardBody, Button, Input } from '../../../../shared/components/ui';
import { Alert } from '../../../../shared/components/feedback/Alert';
import { Spinner } from '../../../../shared/components/feedback/Spinner';
import './PlanFormPage.css';

export default function PlanFormPage() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const isEdit = Boolean(id);

  const { data: planResponse, isLoading: loadingPlan } = useGetPlanByIdQuery(
    Number(id),
    { skip: !isEdit }
  );
  const { data: featuresResponse } = useGetFeaturesQuery();

  const [createPlan, { isLoading: creating, error: createError }] = useCreatePlanMutation();
  const [updatePlan, { isLoading: updating, error: updateError }] = useUpdatePlanMutation();

  const [form, setForm] = useState({
    name: '',
    code: '',
    description: '',
    priceMonthly: 0,
    priceYearly: 0,
    maxUsers: 5,
    maxProducts: 100,
    maxCustomers: 500,
    maxStores: 1,
    trialDays: 14,
  });
  const [selectedFeatureIds, setSelectedFeatureIds] = useState<number[]>([]);

  const plan = planResponse?.data;
  const allFeatures = featuresResponse?.data ?? [];

  useEffect(() => {
    if (plan && isEdit) {
      setForm({
        name: plan.name,
        code: plan.code,
        description: plan.description ?? '',
        priceMonthly: plan.priceMonthly,
        priceYearly: plan.priceYearly,
        maxUsers: plan.maxUsers,
        maxProducts: plan.maxProducts,
        maxCustomers: plan.maxCustomers,
        maxStores: plan.maxStores,
        trialDays: plan.trialDays,
      });
      setSelectedFeatureIds(plan.features.map((f) => f.id));
    }
  }, [plan, isEdit]);

  const handleChange = (field: string) => (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = e.target.type === 'number' ? Number(e.target.value) : e.target.value;
    setForm((prev) => ({ ...prev, [field]: value }));
  };

  const handleFeatureToggle = (featureId: number) => {
    setSelectedFeatureIds((prev) =>
      prev.includes(featureId) ? prev.filter((id) => id !== featureId) : [...prev, featureId]
    );
  };

  const apiError = createError || updateError;
  const errorMessage =
    apiError && 'data' in apiError
      ? (apiError.data as { message?: string })?.message ?? 'An error occurred'
      : apiError
        ? 'An error occurred. Please try again.'
        : null;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const payload = { ...form, featureIds: selectedFeatureIds };
    try {
      if (isEdit) {
        await updatePlan({ id: Number(id), data: payload }).unwrap();
      } else {
        await createPlan(payload).unwrap();
      }
      navigate('/plans');
    } catch {
      // handled by RTK Query
    }
  };

  if (isEdit && loadingPlan) {
    return (
      <div className="plan-form__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="plan-form">
      <div className="plan-form__header">
        <Button variant="ghost" onClick={() => navigate('/plans')}>
          &larr; Back to Plans
        </Button>
        <h1 className="plan-form__title">{isEdit ? 'Edit Plan' : 'Create Plan'}</h1>
      </div>

      <Card>
        <CardHeader>
          <h2 className="plan-form__section-title">Plan Details</h2>
        </CardHeader>
        <CardBody>
          {errorMessage && (
            <Alert type="error" className="plan-form__alert">
              {errorMessage}
            </Alert>
          )}

          <form className="plan-form__form" onSubmit={handleSubmit}>
            <div className="plan-form__grid">
              <Input
                label="Plan Name"
                value={form.name}
                onChange={handleChange('name')}
                required
                fullWidth
              />
              <Input
                label="Code"
                value={form.code}
                onChange={handleChange('code')}
                required
                fullWidth
                disabled={isEdit}
                helperText={isEdit ? 'Code cannot be changed' : 'Unique plan identifier (e.g. BASIC, PRO)'}
              />
              <Input
                label="Monthly Price (INR)"
                type="number"
                min={0}
                step={0.01}
                value={form.priceMonthly}
                onChange={handleChange('priceMonthly')}
                required
                fullWidth
              />
              <Input
                label="Yearly Price (INR)"
                type="number"
                min={0}
                step={0.01}
                value={form.priceYearly}
                onChange={handleChange('priceYearly')}
                required
                fullWidth
              />
            </div>

            <div className="plan-form__full">
              <Input
                label="Description"
                value={form.description}
                onChange={handleChange('description')}
                fullWidth
              />
            </div>

            <h3 className="plan-form__section-subtitle">Limits</h3>
            <div className="plan-form__grid plan-form__grid--4">
              <Input
                label="Max Users"
                type="number"
                min={1}
                value={form.maxUsers}
                onChange={handleChange('maxUsers')}
                required
                fullWidth
              />
              <Input
                label="Max Products"
                type="number"
                min={1}
                value={form.maxProducts}
                onChange={handleChange('maxProducts')}
                required
                fullWidth
              />
              <Input
                label="Max Customers"
                type="number"
                min={1}
                value={form.maxCustomers}
                onChange={handleChange('maxCustomers')}
                required
                fullWidth
              />
              <Input
                label="Max Stores"
                type="number"
                min={1}
                value={form.maxStores}
                onChange={handleChange('maxStores')}
                required
                fullWidth
              />
            </div>

            <div className="plan-form__grid">
              <Input
                label="Trial Days"
                type="number"
                min={0}
                value={form.trialDays}
                onChange={handleChange('trialDays')}
                required
                fullWidth
              />
            </div>

            {allFeatures.length > 0 && (
              <>
                <h3 className="plan-form__section-subtitle">Features</h3>
                <div className="plan-form__features">
                  {allFeatures.map((feature) => (
                    <label key={feature.id} className="plan-form__feature-item">
                      <input
                        type="checkbox"
                        checked={selectedFeatureIds.includes(feature.id)}
                        onChange={() => handleFeatureToggle(feature.id)}
                        className="plan-form__feature-checkbox"
                      />
                      <span className="plan-form__feature-label">
                        {feature.name}
                        {feature.isAddon && <span className="plan-form__addon-badge"> (Add-on)</span>}
                      </span>
                    </label>
                  ))}
                </div>
              </>
            )}

            <div className="plan-form__footer">
              <Button variant="outline" type="button" onClick={() => navigate('/plans')}>
                Cancel
              </Button>
              <Button type="submit" loading={creating || updating}>
                {isEdit ? 'Update Plan' : 'Create Plan'}
              </Button>
            </div>
          </form>
        </CardBody>
      </Card>
    </div>
  );
}
