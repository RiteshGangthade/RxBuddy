import { useState, useEffect } from 'react';
import { Card, CardHeader, CardBody, Button, Input, Badge } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Alert } from '../../../shared/components/feedback';
import { formatDateTime } from '../../../shared/utils/formatters';
import {
  useGetLoyaltyConfigsQuery,
  useSaveLoyaltyConfigMutation,
  useDeleteLoyaltyConfigMutation,
  useLazyGetWalletQuery,
  useGetWalletTransactionsQuery,
  useManualCreditMutation,
  useManualDebitMutation,
  type LoyaltyConfig,
  type WalletTransaction,
  type CustomerWallet,
} from '../loyaltyApi';
import { useGetConfigsQuery, useSaveConfigMutation } from '../../settings/settingsApi';
import './LoyaltyPage.css';

type Tab = 'config' | 'wallet';

const PAGE_SIZE = 15;

export default function LoyaltyPage() {
  const [activeTab, setActiveTab] = useState<Tab>('config');

  return (
    <div className="loyalty-page">
      <h1 className="loyalty-page__title">Loyalty Program</h1>

      <div className="loyalty-page__tabs">
        <button
          className={`loyalty-page__tab ${activeTab === 'config' ? 'loyalty-page__tab--active' : ''}`}
          onClick={() => setActiveTab('config')}
        >
          Configuration
        </button>
        <button
          className={`loyalty-page__tab ${activeTab === 'wallet' ? 'loyalty-page__tab--active' : ''}`}
          onClick={() => setActiveTab('wallet')}
        >
          Wallet Lookup
        </button>
      </div>

      {activeTab === 'config' ? <ConfigTab /> : <WalletTab />}
    </div>
  );
}

/* ── Configuration Tab ── */

function ConfigTab() {
  // Earning rules (per-category/product)
  const { data: configsRes, isLoading, error } = useGetLoyaltyConfigsQuery();
  const [saveConfig, { isLoading: saving }] = useSaveLoyaltyConfigMutation();
  const [deleteConfig] = useDeleteLoyaltyConfigMutation();

  // Point value settings (stored as tenant KV config)
  const { data: kvRes } = useGetConfigsQuery();
  const [saveKv, { isLoading: savingKv }] = useSaveConfigMutation();

  const configs = configsRes?.data ?? [];
  const kvConfigs = kvRes?.data ?? [];

  // Point value settings state
  const [pointValue, setPointValue] = useState('1');
  const [maxRedemptionPct, setMaxRedemptionPct] = useState('50');
  const [settingsSaved, setSettingsSaved] = useState(false);

  // Earning rule form state
  const [ruleType, setRuleType] = useState('DEFAULT');
  const [categoryId, setCategoryId] = useState('');
  const [productId, setProductId] = useState('');
  const [pointsPct, setPointsPct] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  // Load KV settings
  useEffect(() => {
    if (!kvConfigs.length) return;
    const pv = kvConfigs.find(c => c.key === 'LOYALTY_POINT_VALUE');
    const mr = kvConfigs.find(c => c.key === 'LOYALTY_MAX_REDEMPTION_PCT');
    if (pv) setPointValue(pv.value);
    if (mr) setMaxRedemptionPct(mr.value);
  }, [kvConfigs]);

  const handleSaveSettings = async () => {
    setSettingsSaved(false);
    try {
      await saveKv({ key: 'LOYALTY_POINT_VALUE', value: pointValue, description: 'Value of 1 loyalty point in INR' }).unwrap();
      await saveKv({ key: 'LOYALTY_MAX_REDEMPTION_PCT', value: maxRedemptionPct, description: 'Max % of bill payable with points' }).unwrap();
      setSettingsSaved(true);
      setTimeout(() => setSettingsSaved(false), 3000);
    } catch { /* ignore */ }
  };

  const handleSaveRule = async () => {
    setFormError(null);
    if (!pointsPct) { setFormError('Points percentage is required.'); return; }
    if (ruleType === 'CATEGORY' && !categoryId) { setFormError('Category ID is required.'); return; }
    if (ruleType === 'PRODUCT' && !productId) { setFormError('Product ID is required.'); return; }

    try {
      await saveConfig({
        categoryId: ruleType === 'CATEGORY' ? Number(categoryId) : undefined,
        productId: ruleType === 'PRODUCT' ? Number(productId) : undefined,
        pointsPercentage: Number(pointsPct),
      }).unwrap();
      setPointsPct(''); setCategoryId(''); setProductId('');
    } catch {
      setFormError('Failed to save configuration.');
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this loyalty rule?')) return;
    try { await deleteConfig(id).unwrap(); } catch { /* silent */ }
  };

  const ruleLabel = (row: LoyaltyConfig) => {
    if (row.productId) return `Product #${row.productId}`;
    if (row.categoryId) return row.categoryName ?? `Category #${row.categoryId}`;
    return 'All Products (Default)';
  };

  return (
    <div className="loyalty-page__config">
      {/* ── Point Value Settings ── */}
      <Card>
        <CardHeader><h2 className="loyalty-page__section-title">Point Value Settings</h2></CardHeader>
        <CardBody>
          <p className="loyalty-page__hint">Configure how much 1 loyalty point is worth and the maximum redemption limit per bill.</p>
          <div className="loyalty-page__settings-row">
            <Input
              label="1 Point = ₹ ?"
              type="number"
              min="0.01"
              step="0.01"
              value={pointValue}
              onChange={(e) => setPointValue(e.target.value)}
              helperText="e.g., 1 means 1 point = ₹1, 0.5 means 1 point = ₹0.50"
              fullWidth
            />
            <Input
              label="Max Redemption Per Bill (%)"
              type="number"
              min="0"
              max="100"
              step="1"
              value={maxRedemptionPct}
              onChange={(e) => setMaxRedemptionPct(e.target.value)}
              helperText="e.g., 50 means customer can pay max 50% of bill with points"
              fullWidth
            />
            <Button variant="primary" onClick={handleSaveSettings} loading={savingKv}>Save Settings</Button>
          </div>
          {settingsSaved && <Alert type="success">Point value settings saved!</Alert>}
        </CardBody>
      </Card>

      {/* ── Earning Rules ── */}
      <Card>
        <CardHeader><h2 className="loyalty-page__section-title">Earning Rules</h2></CardHeader>
        <CardBody>
          <p className="loyalty-page__hint">Configure what % of the bill amount is earned as loyalty points. Product rules override category rules, which override the default.</p>
          {formError && <Alert type="error" onClose={() => setFormError(null)}>{formError}</Alert>}
          <div className="loyalty-page__rule-form">
            <div className="loyalty-page__field">
              <label className="loyalty-page__label">Applies To</label>
              <select className="loyalty-page__select" value={ruleType} onChange={(e) => setRuleType(e.target.value)}>
                <option value="DEFAULT">All Products (Default)</option>
                <option value="CATEGORY">By Category</option>
                <option value="PRODUCT">By Product</option>
              </select>
            </div>
            {ruleType === 'CATEGORY' && (
              <Input label="Category ID" type="number" value={categoryId} onChange={(e) => setCategoryId(e.target.value)} fullWidth />
            )}
            {ruleType === 'PRODUCT' && (
              <Input label="Product ID" type="number" value={productId} onChange={(e) => setProductId(e.target.value)} fullWidth />
            )}
            <Input label="Points %" type="number" min="0" max="100" step="0.1" value={pointsPct} onChange={(e) => setPointsPct(e.target.value)} helperText="% of bill amount earned as points" fullWidth />
            <Button variant="primary" onClick={handleSaveRule} loading={saving}>Add Rule</Button>
          </div>

          {error && <Alert type="error">Failed to load rules.</Alert>}

          {isLoading ? null : configs.length === 0 ? (
            <p className="loyalty-page__empty">No earning rules configured. Add one above.</p>
          ) : (
            <table className="loyalty-page__rules-table">
              <thead><tr><th>Applies To</th><th>Points %</th><th>Status</th><th></th></tr></thead>
              <tbody>
                {configs.map((c) => (
                  <tr key={c.id}>
                    <td><Badge variant={c.productId ? 'primary' : c.categoryId ? 'warning' : 'default'}>{ruleLabel(c)}</Badge></td>
                    <td className="font-mono">{c.pointsPercentage}%</td>
                    <td><Badge variant={c.active ? 'success' : 'default'}>{c.active ? 'Active' : 'Off'}</Badge></td>
                    <td><Button variant="ghost" size="sm" onClick={() => handleDelete(c.id)}>Delete</Button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </CardBody>
      </Card>
    </div>
  );
}

/* ── Wallet Lookup Tab ── */

function WalletTab() {
  const [searchQuery, setSearchQuery] = useState('');
  const [wallet, setWallet] = useState<CustomerWallet | null>(null);
  const [lookupError, setLookupError] = useState<string | null>(null);
  const [txPage, setTxPage] = useState(0);

  const [triggerGetWallet, { isLoading: searching }] = useLazyGetWalletQuery();

  // Get point value config
  const { data: kvRes } = useGetConfigsQuery();
  const kvConfigs = kvRes?.data ?? [];
  const pointValue = Number(kvConfigs.find(c => c.key === 'LOYALTY_POINT_VALUE')?.value ?? '1');

  const { data: txRes, isLoading: txLoading } = useGetWalletTransactionsQuery(
    { customerId: wallet?.customerId ?? 0, page: txPage, size: PAGE_SIZE },
    { skip: !wallet }
  );

  const [manualCredit, { isLoading: crediting }] = useManualCreditMutation();
  const [manualDebit, { isLoading: debiting }] = useManualDebitMutation();

  const [manualAmount, setManualAmount] = useState('');
  const [manualDesc, setManualDesc] = useState('');

  const transactions = txRes?.data?.content ?? [];
  const txTotalPages = txRes?.data?.totalPages ?? 0;

  const handleSearch = async () => {
    setLookupError(null);
    setWallet(null);
    const q = searchQuery.trim();
    if (!q) return;

    // Try as customer ID (number), otherwise treat as search term
    const customerId = /^\d+$/.test(q) ? Number(q) : null;
    if (!customerId) {
      setLookupError('Enter a Customer ID (number) to look up their wallet.');
      return;
    }

    try {
      const result = await triggerGetWallet(customerId).unwrap();
      if (result.data) {
        setWallet(result.data);
        setTxPage(0);
      } else {
        setLookupError('Wallet not found.');
      }
    } catch {
      setLookupError('Could not find wallet for this customer.');
    }
  };

  const handleManualAction = async (type: 'credit' | 'debit') => {
    if (!wallet || !manualAmount || !manualDesc.trim()) return;
    try {
      const payload = {
        customerId: wallet.customerId,
        amount: Number(manualAmount),
        description: manualDesc.trim(),
      };
      if (type === 'credit') {
        await manualCredit(payload).unwrap();
      } else {
        await manualDebit(payload).unwrap();
      }
      setManualAmount('');
      setManualDesc('');
      const result = await triggerGetWallet(wallet.customerId).unwrap();
      if (result.data) setWallet(result.data);
    } catch {
      /* silent */
    }
  };

  const txColumns = [
    {
      key: 'type',
      label: 'Type',
      render: (row: WalletTransaction) => (
        <Badge variant={row.type === 'CREDIT' ? 'success' : 'danger'}>{row.type}</Badge>
      ),
    },
    {
      key: 'amount',
      label: 'Points',
      render: (row: WalletTransaction) => (
        <span className={row.type === 'CREDIT' ? 'loyalty-page__credit' : 'loyalty-page__debit'}>
          {row.type === 'CREDIT' ? '+' : '-'}{row.amount} pts
        </span>
      ),
    },
    {
      key: 'value',
      label: '₹ Value',
      render: (row: WalletTransaction) => (
        <span className="font-mono">{row.type === 'CREDIT' ? '+' : '-'}₹{(row.amount * pointValue).toFixed(2)}</span>
      ),
    },
    {
      key: 'balanceAfter',
      label: 'Balance After',
      render: (row: WalletTransaction) => `${row.balanceAfter} pts`,
    },
    { key: 'description', label: 'Description', render: (row: WalletTransaction) => row.description },
    {
      key: 'createdAt',
      label: 'Date',
      render: (row: WalletTransaction) => formatDateTime(row.createdAt),
    },
  ];

  const balanceInRs = wallet ? (wallet.balance * pointValue).toFixed(2) : '0.00';

  return (
    <div className="loyalty-page__wallet">
      <Card>
        <CardBody>
          <div className="loyalty-page__search-row">
            <Input
              placeholder="Enter Customer ID..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && handleSearch()}
              fullWidth
            />
            <Button variant="primary" onClick={handleSearch} loading={searching}>
              Look Up
            </Button>
          </div>
          <p className="loyalty-page__hint" style={{marginTop:'0.5rem', marginBottom:0}}>
            Tip: Find Customer ID from Customers page → Wallet button
          </p>
        </CardBody>
      </Card>

      {lookupError && <Alert type="error" onClose={() => setLookupError(null)}>{lookupError}</Alert>}

      {wallet && (
        <>
          {/* Points Card */}
          <div className="loyalty-page__points-card">
            <div className="loyalty-page__points-card-bg" />
            <div className="loyalty-page__points-card-content">
              <div className="loyalty-page__points-card-top">
                <span className="loyalty-page__points-card-label">RXBuddy Loyalty</span>
                <span className="loyalty-page__points-card-name">{wallet.customerName}</span>
              </div>
              <div className="loyalty-page__points-card-balance">
                <span className="loyalty-page__points-card-pts">{wallet.balance} points</span>
                <span className="loyalty-page__points-card-rs">= ₹{balanceInRs}</span>
              </div>
              <div className="loyalty-page__points-card-footer">
                <div><span className="loyalty-page__points-card-sub">Earned</span><span>{wallet.totalEarned} pts</span></div>
                <div><span className="loyalty-page__points-card-sub">Redeemed</span><span>{wallet.totalRedeemed} pts</span></div>
                <div><span className="loyalty-page__points-card-sub">1 pt</span><span>= ₹{pointValue}</span></div>
              </div>
            </div>
          </div>

          <Card className="loyalty-page__manual-action">
            <CardHeader>
              <h2 className="loyalty-page__section-title">Manual Adjustment / Redeem</h2>
            </CardHeader>
            <CardBody>
              <div className="loyalty-page__manual-form">
                <Input
                  label="Amount (pts)"
                  type="number"
                  min="0"
                  value={manualAmount}
                  onChange={(e) => setManualAmount(e.target.value)}
                  fullWidth
                />
                <Input
                  label="Description"
                  value={manualDesc}
                  onChange={(e) => setManualDesc(e.target.value)}
                  placeholder="Reason for adjustment"
                  fullWidth
                />
                <div className="loyalty-page__manual-buttons">
                  <Button variant="primary" onClick={() => handleManualAction('credit')} loading={crediting}>
                    Credit
                  </Button>
                  <Button variant="outline" onClick={() => handleManualAction('debit')} loading={debiting}>
                    Debit
                  </Button>
                </div>
              </div>
            </CardBody>
          </Card>

          <Card>
            <CardHeader>
              <h2 className="loyalty-page__section-title">Transaction History</h2>
            </CardHeader>
            <CardBody>
              <DataTable<Record<string, unknown>>
                columns={txColumns as never}
                data={transactions as unknown as Record<string, unknown>[]}
                loading={txLoading}
                emptyMessage="No transactions found"
                rowKey={(row) => (row as unknown as WalletTransaction).id}
              />
              <Pagination page={txPage} totalPages={txTotalPages} onPageChange={setTxPage} />
            </CardBody>
          </Card>
        </>
      )}
    </div>
  );
}
