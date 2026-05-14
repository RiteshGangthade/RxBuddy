import { useState, useEffect, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  useGetTenantByIdQuery,
  useCreateTenantMutation,
  useUpdateTenantMutation,
} from '../tenantApi';
import { useGetPlansQuery } from '../../plans/planApi';
import { Card, CardHeader, CardBody, Button, Input, Select } from '../../../../shared/components/ui';
import { Alert } from '../../../../shared/components/feedback/Alert';
import { Spinner } from '../../../../shared/components/feedback/Spinner';
import './TenantFormPage.css';

export default function TenantFormPage() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const isEdit = Boolean(id);

  const { data: tenantResponse, isLoading: loadingTenant } = useGetTenantByIdQuery(
    Number(id),
    { skip: !isEdit }
  );
  const { data: plansResponse } = useGetPlansQuery();

  const [createTenant, { isLoading: creating, error: createError }] = useCreateTenantMutation();
  const [updateTenant, { isLoading: updating, error: updateError }] = useUpdateTenantMutation();

  const [form, setForm] = useState({
    name: '',
    ownerName: '',
    phone: '',
    email: '',
    gstin: '',
    drugLicenseNo: '',
    addressLine: '',
    city: '',
    state: '',
    pincode: '',
    planCode: '',
    adminPassword: '',
  });

  const tenant = tenantResponse?.data;

  useEffect(() => {
    if (tenant && isEdit) {
      setForm({
        name: tenant.name ?? '',
        ownerName: tenant.ownerName ?? '',
        phone: tenant.phone ?? '',
        email: tenant.email ?? '',
        gstin: tenant.gstin ?? '',
        drugLicenseNo: tenant.drugLicenseNo ?? '',
        addressLine: tenant.addressLine ?? '',
        city: tenant.city ?? '',
        state: tenant.state ?? '',
        pincode: tenant.pincode ?? '',
        planCode: '',
        adminPassword: '',
      });
    }
  }, [tenant, isEdit]);

  const plans = plansResponse?.data ?? [];
  const planOptions = plans
    .filter((p) => p.isActive)
    .map((p) => ({ value: p.code, label: `${p.name} (${p.code})` }));

  const handleChange = (field: string) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    setForm((prev) => ({ ...prev, [field]: e.target.value }));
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
    try {
      if (isEdit) {
        const { adminPassword: _, planCode: __, ...updateData } = form;
        await updateTenant({ id: Number(id), data: updateData }).unwrap();
      } else {
        await createTenant(form).unwrap();
      }
      navigate('/tenants');
    } catch {
      // Error handled by RTK Query
    }
  };

  if (isEdit && loadingTenant) {
    return (
      <div className="tenant-form__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="tenant-form">
      <div className="tenant-form__header">
        <Button variant="ghost" onClick={() => navigate('/tenants')}>
          &larr; Back to Tenants
        </Button>
        <h1 className="tenant-form__title">
          {isEdit ? 'Edit Tenant' : 'Create Tenant'}
        </h1>
      </div>

      <Card>
        <CardHeader>
          <h2 className="tenant-form__section-title">Tenant Information</h2>
        </CardHeader>
        <CardBody>
          {errorMessage && (
            <Alert type="error" className="tenant-form__alert">
              {errorMessage}
            </Alert>
          )}

          <form className="tenant-form__form" onSubmit={handleSubmit}>
            <div className="tenant-form__grid">
              <Input
                label="Pharmacy Name"
                value={form.name}
                onChange={handleChange('name')}
                required
                fullWidth
              />
              <Input
                label="Owner Name"
                value={form.ownerName}
                onChange={handleChange('ownerName')}
                required
                fullWidth
              />
              <Input
                label="Phone"
                type="tel"
                value={form.phone}
                onChange={handleChange('phone')}
                required
                fullWidth
              />
              <Input
                label="Email"
                type="email"
                value={form.email}
                onChange={handleChange('email')}
                fullWidth
              />
              <Input
                label="GSTIN"
                value={form.gstin}
                onChange={handleChange('gstin')}
                fullWidth
              />
              <Input
                label="Drug License No"
                value={form.drugLicenseNo}
                onChange={handleChange('drugLicenseNo')}
                fullWidth
              />
            </div>

            <h3 className="tenant-form__section-subtitle">Address</h3>
            <div className="tenant-form__grid">
              <Input
                label="Address"
                value={form.addressLine}
                onChange={handleChange('addressLine')}
                fullWidth
              />
              <Input
                label="City"
                value={form.city}
                onChange={handleChange('city')}
                fullWidth
              />
              <Input
                label="State"
                value={form.state}
                onChange={handleChange('state')}
                fullWidth
              />
              <Input
                label="Pincode"
                value={form.pincode}
                onChange={handleChange('pincode')}
                fullWidth
              />
            </div>

            {!isEdit && (
              <>
                <h3 className="tenant-form__section-subtitle">Plan & Admin</h3>
                <div className="tenant-form__grid">
                  <Select
                    label="Plan"
                    options={planOptions}
                    value={form.planCode}
                    onChange={handleChange('planCode')}
                    placeholder="Select a plan"
                    fullWidth
                  />
                  <Input
                    label="Admin Password"
                    type="password"
                    value={form.adminPassword}
                    onChange={handleChange('adminPassword')}
                    required
                    fullWidth
                    helperText="Initial password for the tenant admin"
                  />
                </div>
              </>
            )}

            <div className="tenant-form__footer">
              <Button variant="outline" type="button" onClick={() => navigate('/tenants')}>
                Cancel
              </Button>
              <Button type="submit" loading={creating || updating}>
                {isEdit ? 'Update Tenant' : 'Create Tenant'}
              </Button>
            </div>
          </form>
        </CardBody>
      </Card>
    </div>
  );
}
