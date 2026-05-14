import { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Card, CardHeader, CardBody, Button, Badge, Select, Input, Modal } from '../../../shared/components/ui';
import { DataTable } from '../../../shared/components/data-display';
import { Spinner, Alert } from '../../../shared/components/feedback';
import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters';
import {
  useGetBillByIdQuery,
  useAddPaymentMutation,
  useCancelBillMutation,
  type BillItem,
  type BillPayment,
} from '../billingApi';
import './BillDetailPage.css';

const PAYMENT_MODES = [
  { value: 'CASH', label: 'Cash' },
  { value: 'CARD', label: 'Card' },
  { value: 'UPI', label: 'UPI' },
  { value: 'CREDIT', label: 'Credit' },
];

const statusVariant = (status: string): 'success' | 'warning' | 'danger' | 'default' | 'primary' => {
  switch (status) {
    case 'PAID': return 'success';
    case 'PARTIAL': return 'warning';
    case 'UNPAID': return 'danger';
    case 'DRAFT': return 'primary';
    default: return 'default';
  }
};

export default function BillDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();

  const { data: response, isLoading, error } = useGetBillByIdQuery(Number(id));
  const [addPayment, { isLoading: addingPayment }] = useAddPaymentMutation();
  const [cancelBill, { isLoading: cancelling }] = useCancelBillMutation();

  const [showPayModal, setShowPayModal] = useState(false);
  const [payMode, setPayMode] = useState('CASH');
  const [payAmount, setPayAmount] = useState('');
  const [payRef, setPayRef] = useState('');
  const [actionError, setActionError] = useState<string | null>(null);

  const bill = response?.data;

  if (isLoading) {
    return (
      <div className="bill-detail__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  if (error || !bill) {
    return (
      <div className="bill-detail">
        <Alert type="error">Failed to load bill details.</Alert>
        <Button variant="ghost" onClick={() => navigate('/billing')}>Back to Bills</Button>
      </div>
    );
  }

  const canAddPayment = bill.status !== 'CANCELLED' && bill.status !== 'PAID';
  const canCancel = bill.status !== 'CANCELLED';

  const handleAddPayment = async () => {
    setActionError(null);
    const amount = Number(payAmount);
    if (!amount || amount <= 0) {
      setActionError('Enter a valid amount.');
      return;
    }
    try {
      await addPayment({
        billId: bill.id,
        data: {
          paymentMode: payMode,
          amount,
          referenceNumber: payRef || undefined,
        },
      }).unwrap();
      setShowPayModal(false);
      setPayAmount('');
      setPayRef('');
    } catch {
      setActionError('Failed to add payment.');
    }
  };

  const handleCancel = async () => {
    if (!window.confirm('Are you sure you want to cancel this bill? This action cannot be undone.')) return;
    setActionError(null);
    try {
      await cancelBill(bill.id).unwrap();
    } catch {
      setActionError('Failed to cancel bill.');
    }
  };

  const itemColumns = [
    { key: 'productName', label: 'Product', render: (row: BillItem) => row.productName },
    { key: 'quantity', label: 'Qty', render: (row: BillItem) => String(row.quantity) },
    { key: 'unitPrice', label: 'Unit Price', render: (row: BillItem) => formatCurrency(row.unitPrice) },
    {
      key: 'discount',
      label: 'Discount',
      render: (row: BillItem) => row.discountPercentage > 0 ? `${row.discountPercentage}%` : '-',
    },
    { key: 'taxPercent', label: 'Tax %', render: (row: BillItem) => `${row.taxPercentage}%` },
    { key: 'taxAmount', label: 'Tax', render: (row: BillItem) => formatCurrency(row.taxAmount) },
    { key: 'totalAmount', label: 'Total', render: (row: BillItem) => formatCurrency(row.totalAmount) },
  ];

  const paymentColumns = [
    {
      key: 'paymentDate',
      label: 'Date',
      render: (row: BillPayment) => formatDateTime(row.paymentDate),
    },
    {
      key: 'paymentMode',
      label: 'Mode',
      render: (row: BillPayment) => (
        <Badge variant="primary">{row.paymentMode}</Badge>
      ),
    },
    { key: 'amount', label: 'Amount', render: (row: BillPayment) => formatCurrency(row.amount) },
    {
      key: 'referenceNumber',
      label: 'Reference',
      render: (row: BillPayment) => row.referenceNumber ?? '-',
    },
  ];

  return (
    <div className="bill-detail">
      <div className="bill-detail__header">
        <Button variant="ghost" onClick={() => navigate('/billing')}>
          &larr; Back to Bills
        </Button>
      </div>

      {actionError && <Alert type="error" onClose={() => setActionError(null)}>{actionError}</Alert>}

      {/* Bill Header */}
      <Card className="bill-detail__info-card">
        <CardBody>
          <div className="bill-detail__info-grid">
            <div className="bill-detail__info-main">
              <h1 className="bill-detail__bill-number">Bill #{bill.billNumber}</h1>
              <Badge variant={statusVariant(bill.status)}>{bill.status}</Badge>
            </div>
            <div className="bill-detail__info-details">
              <div className="bill-detail__info-item">
                <span className="bill-detail__info-label">Date</span>
                <span>{formatDateTime(bill.createdAt)}</span>
              </div>
              <div className="bill-detail__info-item">
                <span className="bill-detail__info-label">Customer</span>
                <span>{bill.customerName ?? 'Walk-in'}</span>
              </div>
              {bill.doctorName && (
                <div className="bill-detail__info-item">
                  <span className="bill-detail__info-label">Doctor</span>
                  <span>{bill.doctorName}</span>
                </div>
              )}
              {bill.createdBy && (
                <div className="bill-detail__info-item">
                  <span className="bill-detail__info-label">Created By</span>
                  <span>{bill.createdBy}</span>
                </div>
              )}
            </div>
          </div>
        </CardBody>
      </Card>

      {/* Items */}
      <Card>
        <CardHeader>
          <h2 className="bill-detail__section-title">Items</h2>
        </CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={itemColumns as never}
            data={(bill.items ?? []) as unknown as Record<string, unknown>[]}
            emptyMessage="No items"
            rowKey={(row) => (row as unknown as BillItem).id}
          />
        </CardBody>
      </Card>

      {/* Totals */}
      <Card className="bill-detail__totals-card">
        <CardBody>
          <div className="bill-detail__totals">
            <div className="bill-detail__total-row">
              <span>Subtotal</span>
              <span>{formatCurrency(bill.subtotal)}</span>
            </div>
            {bill.discountAmount > 0 && (
              <div className="bill-detail__total-row bill-detail__total-row--discount">
                <span>Discount ({bill.discountPercentage}%)</span>
                <span>-{formatCurrency(bill.discountAmount)}</span>
              </div>
            )}
            <div className="bill-detail__total-row">
              <span>Tax</span>
              <span>{formatCurrency(bill.taxAmount)}</span>
            </div>
            <div className="bill-detail__total-row bill-detail__total-row--grand">
              <span>Total</span>
              <span>{formatCurrency(bill.totalAmount)}</span>
            </div>
            <div className="bill-detail__total-row">
              <span>Paid</span>
              <span>{formatCurrency(bill.paidAmount)}</span>
            </div>
            {bill.balanceAmount > 0 && (
              <div className="bill-detail__total-row bill-detail__total-row--balance">
                <span>Balance Due</span>
                <span>{formatCurrency(bill.balanceAmount)}</span>
              </div>
            )}
          </div>
        </CardBody>
      </Card>

      {/* Payments */}
      <Card>
        <CardHeader>
          <h2 className="bill-detail__section-title">Payments</h2>
        </CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={paymentColumns as never}
            data={(bill.payments ?? []) as unknown as Record<string, unknown>[]}
            emptyMessage="No payments recorded"
            rowKey={(row) => (row as unknown as BillPayment).id}
          />
        </CardBody>
      </Card>

      {/* Actions */}
      <div className="bill-detail__actions">
        {canAddPayment && (
          <Button variant="primary" onClick={() => setShowPayModal(true)}>
            Add Payment
          </Button>
        )}
        {canCancel && (
          <Button variant="danger" onClick={handleCancel} loading={cancelling}>
            Cancel Bill
          </Button>
        )}
      </div>

      {/* Add Payment Modal */}
      <Modal
        isOpen={showPayModal}
        onClose={() => setShowPayModal(false)}
        title="Add Payment"
        size="sm"
        footer={
          <div className="bill-detail__modal-footer">
            <Button variant="outline" onClick={() => setShowPayModal(false)}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handleAddPayment} loading={addingPayment}>
              Add Payment
            </Button>
          </div>
        }
      >
        <div className="bill-detail__pay-form">
          {actionError && <Alert type="error">{actionError}</Alert>}
          <div className="bill-detail__pay-balance">
            Balance: {formatCurrency(bill.balanceAmount)}
          </div>
          <Select
            label="Payment Mode"
            options={PAYMENT_MODES}
            value={payMode}
            onChange={(e) => setPayMode(e.target.value)}
            fullWidth
          />
          <Input
            label="Amount"
            type="number"
            min={0}
            step={0.01}
            value={payAmount}
            onChange={(e) => setPayAmount(e.target.value)}
            placeholder={String(bill.balanceAmount)}
            fullWidth
          />
          {(payMode === 'CARD' || payMode === 'UPI') && (
            <Input
              label="Reference Number"
              value={payRef}
              onChange={(e) => setPayRef(e.target.value)}
              fullWidth
            />
          )}
        </div>
      </Modal>
    </div>
  );
}
