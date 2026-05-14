import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Card, CardBody, CardHeader, Button, Badge, Input, Select, Modal } from '../../../shared/components/ui';
import { Spinner } from '../../../shared/components/feedback/Spinner';
import { Alert } from '../../../shared/components/feedback';
import { Pagination } from '../../../shared/components/data-display';
import { formatCurrency, formatDateTime, formatDate } from '../../../shared/utils/formatters';
import { useGetDoctorByIdQuery, useGetDoctorCommissionsQuery, usePayDoctorCommissionMutation } from '../doctorApi';
import './DoctorWalletPage.css';

const PAYMENT_METHODS = [
  { value: 'CASH', label: 'Cash' },
  { value: 'BANK_TRANSFER', label: 'Bank Transfer' },
  { value: 'UPI', label: 'UPI' },
  { value: 'CHEQUE', label: 'Cheque' },
];

export default function DoctorWalletPage() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const doctorId = Number(id);

  const { data: doctorRes, isLoading } = useGetDoctorByIdQuery(doctorId);
  const [page, setPage] = useState(0);
  const { data: commissionsRes, isLoading: loadingCommissions } = useGetDoctorCommissionsQuery({
    doctorId, page, size: 20,
  });
  const [payCommission, { isLoading: paying }] = usePayDoctorCommissionMutation();

  const doctor = doctorRes?.data;
  const commissions = commissionsRes?.data?.content ?? [];
  const totalPages = commissionsRes?.data?.totalPages ?? 0;

  // Pay modal
  const [showPayModal, setShowPayModal] = useState(false);
  const [payAmount, setPayAmount] = useState('');
  const [payMethod, setPayMethod] = useState('CASH');
  const [payRef, setPayRef] = useState('');
  const [payDate, setPayDate] = useState(new Date().toISOString().split('T')[0]);
  const [payError, setPayError] = useState<string | null>(null);

  const handlePay = async () => {
    if (!payAmount || Number(payAmount) <= 0) { setPayError('Enter a valid amount.'); return; }
    setPayError(null);
    try {
      await payCommission({
        doctorId,
        data: {
          amount: Number(payAmount),
          paymentDate: payDate,
          paymentMethod: payMethod,
          reference: payRef || undefined,
        },
      }).unwrap();
      setShowPayModal(false);
      setPayAmount(''); setPayRef(''); setPayMethod('CASH');
    } catch (err) {
      const msg = err && typeof err === 'object' && 'data' in err
        ? ((err as { data?: { message?: string } }).data?.message ?? 'Payment failed.') : 'Payment failed.';
      setPayError(msg);
    }
  };

  if (isLoading) return <div className="wallet-page__loading"><Spinner size="lg" /></div>;
  if (!doctor) return <div className="wallet-page"><Alert type="error">Doctor not found.</Alert></div>;

  const pendingAmount = doctor.pendingCommission ?? 0;
  const totalEarned = commissions.reduce((s, c) => s + c.commissionAmount, 0);
  const totalPaid = commissions.filter(c => c.status === 'PAID').reduce((s, c) => s + c.commissionAmount, 0);

  return (
    <div className="wallet-page">
      <div className="wallet-page__header">
        <Button variant="ghost" onClick={() => navigate('/doctors')}>&larr; Doctors</Button>
        <h1 className="wallet-page__title">Doctor Commission Wallet</h1>
      </div>

      {/* ── Credit Card UI (Doctor) ── */}
      <div className="wallet-card wallet-card--doctor">
        <div className="wallet-card__bg" />
        <div className="wallet-card__content">
          <div className="wallet-card__top">
            <span className="wallet-card__label">RXBuddy Commission</span>
            <span className="wallet-card__chip" />
          </div>
          <div className="wallet-card__balance">
            <span className="wallet-card__balance-label">Pending Commission</span>
            <span className="wallet-card__balance-value">{formatCurrency(pendingAmount)}</span>
          </div>
          <div className="wallet-card__details">
            <div className="wallet-card__detail">
              <span className="wallet-card__detail-label">Doctor</span>
              <span className="wallet-card__detail-value">Dr. {doctor.name}</span>
            </div>
            <div className="wallet-card__detail">
              <span className="wallet-card__detail-label">Specialization</span>
              <span className="wallet-card__detail-value">{doctor.specialization ?? '-'}</span>
            </div>
            <div className="wallet-card__detail">
              <span className="wallet-card__detail-label">Commission</span>
              <span className="wallet-card__detail-value">
                {doctor.commissionType === 'PERCENTAGE' ? `${doctor.commissionValue}%` : formatCurrency(doctor.commissionValue)}
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* ── Stats + Pay Button ── */}
      <div className="wallet-page__doctor-actions">
        <div className="wallet-page__stats">
          <Card className="wallet-page__stat">
            <CardBody>
              <span className="wallet-page__stat-label">Total Earned</span>
              <span className="wallet-page__stat-value">{formatCurrency(totalEarned)}</span>
            </CardBody>
          </Card>
          <Card className="wallet-page__stat">
            <CardBody>
              <span className="wallet-page__stat-label">Total Paid</span>
              <span className="wallet-page__stat-value">{formatCurrency(totalPaid)}</span>
            </CardBody>
          </Card>
          <Card className="wallet-page__stat wallet-page__stat--due">
            <CardBody>
              <span className="wallet-page__stat-label">Pending</span>
              <span className="wallet-page__stat-value">{formatCurrency(pendingAmount)}</span>
            </CardBody>
          </Card>
        </div>
        {pendingAmount > 0 && (
          <Button variant="primary" onClick={() => { setPayAmount(String(pendingAmount)); setShowPayModal(true); }}>
            Record Payout
          </Button>
        )}
      </div>

      {/* ── Commission History ── */}
      <Card>
        <CardHeader><h2 className="wallet-page__section-title">Commission History</h2></CardHeader>
        <CardBody>
          {loadingCommissions ? (
            <div className="wallet-page__loading"><Spinner /></div>
          ) : commissions.length === 0 ? (
            <p className="wallet-page__empty">No commission records found.</p>
          ) : (
            <>
              <div className="wallet-page__commissions">
                {commissions.map((c) => (
                  <div key={c.id} className="wallet-page__commission">
                    <div className="wallet-page__commission-left">
                      <span className="wallet-page__bill-number">{c.billNumber}</span>
                      <span className="wallet-page__bill-date">{formatDateTime(c.createdAt)}</span>
                      <span className="wallet-page__commission-detail">
                        Bill: {formatCurrency(c.billAmount)}
                      </span>
                    </div>
                    <div className="wallet-page__commission-right">
                      <span className="wallet-page__commission-amount">{formatCurrency(c.commissionAmount)}</span>
                      <Badge variant={c.status === 'PAID' ? 'success' : 'warning'}>{c.status}</Badge>
                      {c.status === 'PAID' && c.paidAt && (
                        <span className="wallet-page__commission-paid">Paid {formatDate(c.paidAt)}</span>
                      )}
                    </div>
                  </div>
                ))}
              </div>
              <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
            </>
          )}
        </CardBody>
      </Card>

      {/* ── Pay Commission Modal ── */}
      <Modal isOpen={showPayModal} onClose={() => setShowPayModal(false)} title="Record Commission Payout" size="sm">
        <div className="wallet-page__pay-form">
          {payError && <Alert type="error">{payError}</Alert>}
          <Input label="Amount" type="number" value={payAmount} onChange={(e) => setPayAmount(e.target.value)} fullWidth />
          <Input label="Payment Date" type="date" value={payDate} onChange={(e) => setPayDate(e.target.value)} fullWidth />
          <Select label="Payment Method" options={PAYMENT_METHODS} value={payMethod} onChange={(e) => setPayMethod(e.target.value)} fullWidth />
          <Input label="Reference (Transaction ID / Cheque No)" value={payRef} onChange={(e) => setPayRef(e.target.value)} fullWidth />
          <div className="wallet-page__pay-actions">
            <Button variant="outline" onClick={() => setShowPayModal(false)}>Cancel</Button>
            <Button variant="primary" onClick={handlePay} loading={paying}>Record Payment</Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
