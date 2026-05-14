import { useNavigate, useParams } from 'react-router-dom';
import { Card, CardBody, CardHeader, Button, Badge } from '../../../shared/components/ui';
import { Spinner } from '../../../shared/components/feedback/Spinner';
import { Alert } from '../../../shared/components/feedback';
import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters';
import { useGetCustomerByIdQuery } from '../customerApi';
import { useLazyGetCustomerRecentBillsQuery, type Bill } from '../../billing/billingApi';
import { useGetConfigsQuery } from '../../settings/settingsApi';
import { useEffect } from 'react';
import './CustomerWalletPage.css';

export default function CustomerWalletPage() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const customerId = Number(id);

  const { data: customerRes, isLoading, error } = useGetCustomerByIdQuery(customerId);
  const [triggerBills, { data: billsRes }] = useLazyGetCustomerRecentBillsQuery();
  const { data: kvRes } = useGetConfigsQuery();

  const customer = customerRes?.data;
  const bills: Bill[] = billsRes?.data ?? [];
  const pointValue = Number((kvRes?.data ?? []).find(c => c.key === 'LOYALTY_POINT_VALUE')?.value ?? '1');

  useEffect(() => {
    if (customerId) triggerBills(customerId);
  }, [customerId, triggerBills]);

  const statusVariant = (s: string): 'success' | 'danger' | 'warning' | 'primary' => {
    switch (s) { case 'PAID': return 'success'; case 'CANCELLED': return 'danger'; case 'PARTIAL': return 'warning'; default: return 'primary'; }
  };

  if (isLoading) return <div className="wallet-page__loading"><Spinner size="lg" /></div>;
  if (error || !customer) return <div className="wallet-page"><Alert type="error">Failed to load customer.</Alert></div>;

  const totalSpent = bills.filter(b => b.status !== 'CANCELLED').reduce((s, b) => s + b.totalAmount, 0);
  const totalDue = bills.filter(b => b.status === 'PARTIAL' || b.status === 'UNPAID').reduce((s, b) => s + b.balanceAmount, 0);

  return (
    <div className="wallet-page">
      <div className="wallet-page__header">
        <Button variant="ghost" onClick={() => navigate('/customers')}>&larr; Customers</Button>
        <h1 className="wallet-page__title">Customer Wallet</h1>
      </div>

      {/* ── Credit Card UI ── */}
      <div className="wallet-card">
        <div className="wallet-card__bg" />
        <div className="wallet-card__content">
          <div className="wallet-card__top">
            <span className="wallet-card__label">RXBuddy</span>
            <span className="wallet-card__chip" />
          </div>
          <div className="wallet-card__balance">
            <span className="wallet-card__balance-label">Loyalty Points</span>
            <span className="wallet-card__balance-value">{customer.walletBalance ?? 0} pts</span>
            <span className="wallet-card__balance-sub">= ₹{((customer.walletBalance ?? 0) * pointValue).toFixed(2)}</span>
          </div>
          <div className="wallet-card__details">
            <div className="wallet-card__detail">
              <span className="wallet-card__detail-label">Name</span>
              <span className="wallet-card__detail-value">{customer.name}</span>
            </div>
            <div className="wallet-card__detail">
              <span className="wallet-card__detail-label">Phone</span>
              <span className="wallet-card__detail-value">{customer.phone}</span>
            </div>
            <div className="wallet-card__detail">
              <span className="wallet-card__detail-label">Customer ID</span>
              <span className="wallet-card__detail-value">CUS-{String(customer.id).padStart(5, '0')}</span>
            </div>
          </div>
        </div>
      </div>

      {/* ── Stats Row ── */}
      <div className="wallet-page__stats">
        <Card className="wallet-page__stat">
          <CardBody>
            <span className="wallet-page__stat-label">Total Spent</span>
            <span className="wallet-page__stat-value">{formatCurrency(totalSpent)}</span>
          </CardBody>
        </Card>
        <Card className="wallet-page__stat">
          <CardBody>
            <span className="wallet-page__stat-label">Total Bills</span>
            <span className="wallet-page__stat-value">{bills.length}</span>
          </CardBody>
        </Card>
        <Card className="wallet-page__stat wallet-page__stat--due">
          <CardBody>
            <span className="wallet-page__stat-label">Pending Due</span>
            <span className="wallet-page__stat-value">{formatCurrency(totalDue)}</span>
          </CardBody>
        </Card>
        <Card className="wallet-page__stat">
          <CardBody>
            <span className="wallet-page__stat-label">Type</span>
            <span className="wallet-page__stat-value">{customer.customerType}</span>
          </CardBody>
        </Card>
      </div>

      {/* ── Past Bills ── */}
      <Card>
        <CardHeader><h2 className="wallet-page__section-title">Purchase History</h2></CardHeader>
        <CardBody>
          {bills.length === 0 ? (
            <p className="wallet-page__empty">No purchase history found.</p>
          ) : (
            <div className="wallet-page__bills">
              {bills.map((bill) => (
                <div key={bill.id} className="wallet-page__bill" onClick={() => navigate(`/billing/${bill.id}`)}>
                  <div className="wallet-page__bill-left">
                    <span className="wallet-page__bill-number">{bill.billNumber}</span>
                    <span className="wallet-page__bill-date">{formatDateTime(bill.createdAt)}</span>
                    {bill.items?.length > 0 && (
                      <span className="wallet-page__bill-items">
                        {bill.items.slice(0, 2).map(i => i.productName).join(', ')}
                        {bill.items.length > 2 && ` +${bill.items.length - 2} more`}
                      </span>
                    )}
                  </div>
                  <div className="wallet-page__bill-right">
                    <span className="wallet-page__bill-amount">{formatCurrency(bill.totalAmount)}</span>
                    <Badge variant={statusVariant(bill.status)}>{bill.status}</Badge>
                    {bill.balanceAmount > 0 && (
                      <span className="wallet-page__bill-due">Due: {formatCurrency(bill.balanceAmount)}</span>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardBody>
      </Card>
    </div>
  );
}
