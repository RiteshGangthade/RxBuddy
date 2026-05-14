import { useState, useEffect } from 'react';
import { Card, CardHeader, CardBody, Button, Input, Modal, Badge } from '../../../shared/components/ui';
import { DataTable } from '../../../shared/components/data-display';
import { Spinner, Alert } from '../../../shared/components/feedback';
import {
  useGetConfigsQuery,
  useSaveConfigMutation,
  useDeleteConfigMutation,
  useGetTaxConfigsQuery,
  useCreateTaxConfigMutation,
  useUpdateTaxConfigMutation,
  useDeleteTaxConfigMutation,
  useGetThemeQuery,
  useSaveThemeMutation,
  useGetDiscountConfigsQuery,
  useSaveDiscountConfigMutation,
  useDeleteDiscountConfigMutation,
  type TenantConfig,
  type TaxConfig,
  type DiscountConfig,
} from '../settingsApi';
import './SettingsPage.css';

type Tab = 'general' | 'tax' | 'discounts' | 'theme';

export default function SettingsPage() {
  const [activeTab, setActiveTab] = useState<Tab>('general');

  const tabs: { key: Tab; label: string }[] = [
    { key: 'general', label: 'General' },
    { key: 'tax', label: 'Tax' },
    { key: 'discounts', label: 'Discounts' },
    { key: 'theme', label: 'Theme' },
  ];

  return (
    <div className="settings-page">
      <h1 className="settings-page__title">Settings</h1>

      <div className="settings-page__tabs">
        {tabs.map((tab) => (
          <button
            key={tab.key}
            className={`settings-page__tab ${activeTab === tab.key ? 'settings-page__tab--active' : ''}`}
            onClick={() => setActiveTab(tab.key)}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {activeTab === 'general' && <GeneralTab />}
      {activeTab === 'tax' && <TaxTab />}
      {activeTab === 'discounts' && <DiscountsTab />}
      {activeTab === 'theme' && <ThemeTab />}
    </div>
  );
}

/* ── General Tab ── */

function GeneralTab() {
  const { data: res, isLoading, error } = useGetConfigsQuery();
  const [saveConfig, { isLoading: saving }] = useSaveConfigMutation();
  const [deleteConfig] = useDeleteConfigMutation();

  const [showModal, setShowModal] = useState(false);
  const [editKey, setEditKey] = useState('');
  const [editValue, setEditValue] = useState('');
  const [editDesc, setEditDesc] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  const configs = res?.data ?? [];

  const openAdd = () => {
    setEditKey('');
    setEditValue('');
    setEditDesc('');
    setFormError(null);
    setShowModal(true);
  };

  const openEdit = (cfg: TenantConfig) => {
    setEditKey(cfg.key);
    setEditValue(cfg.value);
    setEditDesc(cfg.description ?? '');
    setFormError(null);
    setShowModal(true);
  };

  const handleSave = async () => {
    setFormError(null);
    if (!editKey.trim() || !editValue.trim()) {
      setFormError('Key and value are required.');
      return;
    }
    try {
      await saveConfig({
        key: editKey.trim(),
        value: editValue.trim(),
        description: editDesc.trim() || undefined,
      }).unwrap();
      setShowModal(false);
    } catch {
      setFormError('Failed to save config.');
    }
  };

  const handleDelete = async (key: string) => {
    if (!window.confirm('Delete this configuration?')) return;
    try {
      await deleteConfig(key).unwrap();
    } catch {
      /* silent */
    }
  };

  const columns = [
    { key: 'key', label: 'Key', render: (row: TenantConfig) => <strong>{row.key}</strong> },
    { key: 'value', label: 'Value', render: (row: TenantConfig) => row.value },
    { key: 'description', label: 'Description', render: (row: TenantConfig) => row.description ?? '-' },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: TenantConfig) => (
        <div className="settings-page__actions">
          <Button variant="ghost" size="sm" onClick={() => openEdit(row)}>Edit</Button>
          <Button variant="ghost" size="sm" onClick={() => handleDelete(row.key)}>Delete</Button>
        </div>
      ),
    },
  ];

  if (isLoading) return <div className="settings-page__spinner"><Spinner size="lg" /></div>;
  if (error) return <Alert type="error">Failed to load configurations.</Alert>;

  return (
    <div className="settings-page__content">
      <div className="settings-page__section-header">
        <h2 className="settings-page__section-title">Configuration</h2>
        <Button variant="primary" size="sm" onClick={openAdd}>Add Config</Button>
      </div>
      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={configs as unknown as Record<string, unknown>[]}
            loading={false}
            emptyMessage="No configurations"
            rowKey={(row) => (row as unknown as TenantConfig).id}
          />
        </CardBody>
      </Card>

      <Modal
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        title="Configuration"
        footer={
          <div className="settings-page__modal-footer">
            <Button variant="outline" onClick={() => setShowModal(false)}>Cancel</Button>
            <Button variant="primary" onClick={handleSave} loading={saving}>Save</Button>
          </div>
        }
      >
        {formError && <Alert type="error" onClose={() => setFormError(null)}>{formError}</Alert>}
        <div className="settings-page__modal-form">
          <Input label="Key *" value={editKey} onChange={(e) => setEditKey(e.target.value)} fullWidth />
          <Input label="Value *" value={editValue} onChange={(e) => setEditValue(e.target.value)} fullWidth />
          <Input label="Description" value={editDesc} onChange={(e) => setEditDesc(e.target.value)} fullWidth />
        </div>
      </Modal>
    </div>
  );
}

/* ── Tax Tab ── */

function TaxTab() {
  const { data: res, isLoading, error } = useGetTaxConfigsQuery();
  const [createTax, { isLoading: creating }] = useCreateTaxConfigMutation();
  const [updateTax, { isLoading: updating }] = useUpdateTaxConfigMutation();
  const [deleteTax] = useDeleteTaxConfigMutation();

  const [showModal, setShowModal] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [taxName, setTaxName] = useState('');
  const [hsnCode, setHsnCode] = useState('');
  const [gstRate, setGstRate] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  const configs = res?.data ?? [];

  const openAdd = () => {
    setEditingId(null);
    setTaxName('');
    setHsnCode('');
    setGstRate('');
    setFormError(null);
    setShowModal(true);
  };

  const openEdit = (cfg: TaxConfig) => {
    setEditingId(cfg.id);
    setTaxName(cfg.name);
    setHsnCode(cfg.hsnCode);
    setGstRate(String(cfg.gstRate));
    setFormError(null);
    setShowModal(true);
  };

  const handleSave = async () => {
    setFormError(null);
    if (!taxName.trim() || !hsnCode.trim() || !gstRate) {
      setFormError('All fields are required.');
      return;
    }
    try {
      const payload = {
        name: taxName.trim(),
        hsnCode: hsnCode.trim(),
        gstRate: Number(gstRate),
      };
      if (editingId) {
        await updateTax({ id: editingId, data: payload }).unwrap();
      } else {
        await createTax(payload).unwrap();
      }
      setShowModal(false);
    } catch {
      setFormError('Failed to save tax configuration.');
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this tax configuration?')) return;
    try {
      await deleteTax(id).unwrap();
    } catch {
      /* silent */
    }
  };

  const columns = [
    { key: 'name', label: 'Name', render: (row: TaxConfig) => row.name },
    { key: 'hsnCode', label: 'HSN Code', render: (row: TaxConfig) => row.hsnCode },
    { key: 'gstRate', label: 'GST Rate', render: (row: TaxConfig) => `${row.gstRate}%` },
    { key: 'cgstRate', label: 'CGST', render: (row: TaxConfig) => `${row.cgstRate}%` },
    { key: 'sgstRate', label: 'SGST', render: (row: TaxConfig) => `${row.sgstRate}%` },
    {
      key: 'status',
      label: 'Status',
      render: (row: TaxConfig) => (
        <Badge variant={row.active ? 'success' : 'default'}>
          {row.active ? 'Active' : 'Inactive'}
        </Badge>
      ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: TaxConfig) => (
        <div className="settings-page__actions">
          <Button variant="ghost" size="sm" onClick={() => openEdit(row)}>Edit</Button>
          <Button variant="ghost" size="sm" onClick={() => handleDelete(row.id)}>Delete</Button>
        </div>
      ),
    },
  ];

  if (isLoading) return <div className="settings-page__spinner"><Spinner size="lg" /></div>;
  if (error) return <Alert type="error">Failed to load tax configurations.</Alert>;

  return (
    <div className="settings-page__content">
      <div className="settings-page__section-header">
        <h2 className="settings-page__section-title">Tax Configurations</h2>
        <Button variant="primary" size="sm" onClick={openAdd}>Add Tax Config</Button>
      </div>
      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={configs as unknown as Record<string, unknown>[]}
            loading={false}
            emptyMessage="No tax configurations"
            rowKey={(row) => (row as unknown as TaxConfig).id}
          />
        </CardBody>
      </Card>

      <Modal
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        title={editingId ? 'Edit Tax Config' : 'Add Tax Config'}
        footer={
          <div className="settings-page__modal-footer">
            <Button variant="outline" onClick={() => setShowModal(false)}>Cancel</Button>
            <Button variant="primary" onClick={handleSave} loading={creating || updating}>Save</Button>
          </div>
        }
      >
        {formError && <Alert type="error" onClose={() => setFormError(null)}>{formError}</Alert>}
        <div className="settings-page__modal-form">
          <Input label="Name *" value={taxName} onChange={(e) => setTaxName(e.target.value)} fullWidth />
          <Input label="HSN Code *" value={hsnCode} onChange={(e) => setHsnCode(e.target.value)} fullWidth />
          <Input
            label="GST Rate (%) *"
            type="number"
            min="0"
            max="28"
            step="0.1"
            value={gstRate}
            onChange={(e) => setGstRate(e.target.value)}
            helperText="CGST and SGST will be auto-calculated as half"
            fullWidth
          />
        </div>
      </Modal>
    </div>
  );
}

/* ── Theme Tab ── */

function ThemeTab() {
  const { data: res, isLoading } = useGetThemeQuery();
  const [saveTheme, { isLoading: saving }] = useSaveThemeMutation();

  const [storeName, setStoreName] = useState('');
  const [primaryColor, setPrimaryColor] = useState('#6366f1');
  const [secondaryColor, setSecondaryColor] = useState('#64748b');
  const [accentColor, setAccentColor] = useState('#f59e0b');
  const [receiptHeader, setReceiptHeader] = useState('');
  const [receiptFooter, setReceiptFooter] = useState('');
  const [success, setSuccess] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!res?.data) return;
    const t = res.data;
    setStoreName(t.storeNameDisplay ?? '');
    setPrimaryColor(t.primaryColor ?? '#6366f1');
    setSecondaryColor(t.secondaryColor ?? '#64748b');
    setAccentColor(t.accentColor ?? '#f59e0b');
    setReceiptHeader(t.receiptHeader ?? '');
    setReceiptFooter(t.receiptFooter ?? '');
  }, [res]);

  const handleSave = async () => {
    setError(null);
    setSuccess(false);
    try {
      await saveTheme({
        storeNameDisplay: storeName.trim(),
        primaryColor,
        secondaryColor,
        accentColor,
        receiptHeader: receiptHeader.trim(),
        receiptFooter: receiptFooter.trim(),
      }).unwrap();
      setSuccess(true);
    } catch {
      setError('Failed to save theme.');
    }
  };

  if (isLoading) return <div className="settings-page__spinner"><Spinner size="lg" /></div>;

  return (
    <div className="settings-page__content">
      {success && <Alert type="success" onClose={() => setSuccess(false)}>Theme saved successfully.</Alert>}
      {error && <Alert type="error" onClose={() => setError(null)}>{error}</Alert>}

      <Card>
        <CardHeader>
          <h2 className="settings-page__section-title">White Label / Branding</h2>
        </CardHeader>
        <CardBody>
          <div className="settings-page__theme-form">
            <Input
              label="Store Name"
              value={storeName}
              onChange={(e) => setStoreName(e.target.value)}
              fullWidth
            />
            <div className="settings-page__color-row">
              <div className="settings-page__color-field">
                <label className="settings-page__label">Primary Color</label>
                <div className="settings-page__color-input-group">
                  <input
                    type="color"
                    value={primaryColor}
                    onChange={(e) => setPrimaryColor(e.target.value)}
                    className="settings-page__color-picker"
                  />
                  <span className="settings-page__color-value">{primaryColor}</span>
                </div>
              </div>
              <div className="settings-page__color-field">
                <label className="settings-page__label">Secondary Color</label>
                <div className="settings-page__color-input-group">
                  <input
                    type="color"
                    value={secondaryColor}
                    onChange={(e) => setSecondaryColor(e.target.value)}
                    className="settings-page__color-picker"
                  />
                  <span className="settings-page__color-value">{secondaryColor}</span>
                </div>
              </div>
              <div className="settings-page__color-field">
                <label className="settings-page__label">Accent Color</label>
                <div className="settings-page__color-input-group">
                  <input
                    type="color"
                    value={accentColor}
                    onChange={(e) => setAccentColor(e.target.value)}
                    className="settings-page__color-picker"
                  />
                  <span className="settings-page__color-value">{accentColor}</span>
                </div>
              </div>
            </div>
            <div className="settings-page__textarea-group">
              <label className="settings-page__label">Receipt Header</label>
              <textarea
                className="settings-page__textarea"
                value={receiptHeader}
                onChange={(e) => setReceiptHeader(e.target.value)}
                rows={3}
                placeholder="Text shown at the top of receipts..."
              />
            </div>
            <div className="settings-page__textarea-group">
              <label className="settings-page__label">Receipt Footer</label>
              <textarea
                className="settings-page__textarea"
                value={receiptFooter}
                onChange={(e) => setReceiptFooter(e.target.value)}
                rows={3}
                placeholder="Text shown at the bottom of receipts..."
              />
            </div>
            <div className="settings-page__theme-actions">
              <Button variant="primary" onClick={handleSave} loading={saving}>
                Save Theme
              </Button>
            </div>
          </div>
        </CardBody>
      </Card>
    </div>
  );
}

/* ── Discounts Tab ── */

function DiscountsTab() {
  const { data: res, isLoading } = useGetDiscountConfigsQuery();
  const [saveDiscount, { isLoading: saving }] = useSaveDiscountConfigMutation();
  const [deleteDiscount] = useDeleteDiscountConfigMutation();

  const [configType, setConfigType] = useState('DEFAULT');
  const [categoryId, setCategoryId] = useState('');
  const [productId, setProductId] = useState('');
  const [pct, setPct] = useState('');
  const [customerType, setCustomerType] = useState('');
  const [error, setError] = useState<string | null>(null);

  const configs: DiscountConfig[] = res?.data ?? [];

  const handleSave = async () => {
    if (!pct || Number(pct) < 0) { setError('Enter a valid discount percentage.'); return; }
    setError(null);

    const targetCatId = configType === 'CATEGORY' ? Number(categoryId) : null;
    const targetProdId = configType === 'PRODUCT' ? Number(productId) : null;
    const targetCustType = customerType || null;

    // Check for existing active config with same criteria
    const existing = configs.find((c) => {
      if (configType === 'DEFAULT') return c.configType === 'FLAT' && c.customerType === targetCustType;
      if (configType === 'CATEGORY') return c.configType === 'CATEGORY_WISE' && c.categoryId === targetCatId && c.customerType === targetCustType;
      if (configType === 'PRODUCT') return c.configType === 'PRODUCT_WISE' && c.productId === targetProdId && c.customerType === targetCustType;
      return false;
    });

    if (existing) {
      const action = window.confirm(
        `A discount of ${existing.discountPercentage}% already exists for this criteria.\n\n` +
        `Click OK to replace it with ${pct}%, or Cancel to keep the existing one.`
      );
      if (!action) return;
      // Delete the old one first
      try { await deleteDiscount(existing.id).unwrap(); } catch { /* continue */ }
    }

    try {
      await saveDiscount({
        categoryId: targetCatId,
        productId: targetProdId,
        discountPercentage: Number(pct),
        customerType: targetCustType,
      }).unwrap();
      setPct(''); setCategoryId(''); setProductId(''); setCustomerType('');
    } catch {
      setError('Failed to save discount configuration.');
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this discount rule?')) return;
    try { await deleteDiscount(id).unwrap(); } catch { /* ignore */ }
  };

  const typeLabel = (c: DiscountConfig) => {
    if (c.configType === 'PRODUCT_WISE') return `Product #${c.productId}`;
    if (c.configType === 'CATEGORY_WISE') return `Category #${c.categoryId}`;
    return 'All Products';
  };

  if (isLoading) return <div className="settings-page__loading"><Spinner size="lg" /></div>;

  return (
    <div className="settings-page__section">
      <Card>
        <CardHeader><h2>Discount Configuration</h2></CardHeader>
        <CardBody>
          {error && <Alert type="error" onClose={() => setError(null)}>{error}</Alert>}

          <div className="settings-page__discount-form">
            <div className="settings-page__discount-row">
              <div className="settings-page__field">
                <label className="settings-page__label">Applies To</label>
                <select className="settings-page__select" value={configType} onChange={(e) => setConfigType(e.target.value)}>
                  <option value="DEFAULT">All Products (Default)</option>
                  <option value="CATEGORY">By Category</option>
                  <option value="PRODUCT">By Product</option>
                </select>
              </div>

              {configType === 'CATEGORY' && (
                <Input label="Category ID" type="number" value={categoryId} onChange={(e) => setCategoryId(e.target.value)} fullWidth />
              )}

              {configType === 'PRODUCT' && (
                <Input label="Product ID" type="number" value={productId} onChange={(e) => setProductId(e.target.value)} fullWidth />
              )}

              <Input label="Discount %" type="number" value={pct} min={0} max={100} step={0.01} onChange={(e) => setPct(e.target.value)} fullWidth />

              <div className="settings-page__field">
                <label className="settings-page__label">Customer Type</label>
                <select className="settings-page__select" value={customerType} onChange={(e) => setCustomerType(e.target.value)}>
                  <option value="">All Customers</option>
                  <option value="REGULAR">Regular</option>
                  <option value="WHOLESALE">Wholesale</option>
                  <option value="VIP">VIP</option>
                </select>
              </div>

              <Button variant="primary" onClick={handleSave} loading={saving}>Add</Button>
            </div>
          </div>

          {configs.length > 0 && (
            <div className="settings-page__discount-list">
              <table className="settings-page__discount-table">
                <thead>
                  <tr><th>Applies To</th><th>Discount %</th><th>Customer</th><th>Status</th><th></th></tr>
                </thead>
                <tbody>
                  {configs.map((c) => (
                    <tr key={c.id}>
                      <td><Badge variant={c.configType === 'PRODUCT_WISE' ? 'primary' : c.configType === 'CATEGORY_WISE' ? 'warning' : 'default'}>{typeLabel(c)}</Badge></td>
                      <td className="font-mono">{c.discountPercentage}%</td>
                      <td>{c.customerType ?? 'All'}</td>
                      <td><Badge variant={c.isActive ? 'success' : 'default'}>{c.isActive ? 'Active' : 'Off'}</Badge></td>
                      <td><Button variant="ghost" size="sm" onClick={() => handleDelete(c.id)}>Delete</Button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {configs.length === 0 && (
            <p className="settings-page__empty">No discount rules configured yet. Add one above.</p>
          )}
        </CardBody>
      </Card>
    </div>
  );
}
