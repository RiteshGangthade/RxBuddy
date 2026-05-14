import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Card, CardHeader, CardBody, Button, Badge, Input, Select, Modal } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Spinner, Alert } from '../../../shared/components/feedback';
import { formatCurrency, formatDate } from '../../../shared/utils/formatters';
import {
  useGetDoctorByIdQuery,
  useGetDoctorCommissionsQuery,
  usePayDoctorCommissionMutation,
  type DoctorCommission,
} from '../doctorApi';
import './DoctorCommissionsPage.css';

const PAGE_SIZE = 15;

const PAYMENT_METHOD_OPTIONS = [
  { value: 'CASH', label: 'Cash' },
  { value: 'BANK_TRANSFER', label: 'Bank Transfer' },
  { value: 'UPI', label: 'UPI' },
  { value: 'CHEQUE', label: 'Cheque' },
];

export default function DoctorCommissionsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const doctorId = Number(id);

  const [page, setPage] = useState(0);
  const [showPayModal, setShowPayModal] = useState(false);
  const [payAmount, setPayAmount] = useState('');
  const [paymentDate, setPaymentDate] = useState(new Date().toISOString().split('T')[0]);
  const [paymentMethod, setPaymentMethod] = useState('CASH');
  const [paymentRef, setPaymentRef] = useState('');
  const [payError, setPayError] = useState<string | null>(null);

  const { data: doctorRes, isLoading: doctorLoading } = useGetDoctorByIdQuery(doctorId);
  const { data: commissionsRes, isLoading: commissionsLoading } = useGetDoctorCommissionsQuery({
    doctorId,
    page,
    size: PAGE_SIZE,
  });
  const [payCommission, { isLoading: paying }] = usePayDoctorCommissionMutation();

  const doctor = doctorRes?.data;
  const commissions = commissionsRes?.data?.content ?? [];
  const totalPages = commissionsRes?.data?.totalPages ?? 0;

  const handlePay = async () => {
    setPayError(null);
    if (!payAmount || Number(payAmount) <= 0) {
      setPayError('Enter a valid amount.');
      return;
    }

    try {
      await payCommission({
        doctorId,
        data: {
          amount: Number(payAmount),
          paymentDate,
          paymentMethod,
          reference: paymentRef.trim() || undefined,
        },
      }).unwrap();
      setShowPayModal(false);
      setPayAmount('');
      setPaymentRef('');
    } catch {
      setPayError('Failed to record payment.');
    }
  };

  const statusVariant = (status: string): 'success' | 'warning' => {
    return status === 'PAID' ? 'success' : 'warning';
  };

  const columns = [
    { key: 'billNumber', label: 'Bill #', render: (row: DoctorCommission) => row.billNumber },
    {
      key: 'billAmount',
      label: 'Bill Amount',
      render: (row: DoctorCommission) => formatCurrency(row.billAmount),
    },
    {
      key: 'commissionAmount',
      label: 'Commission',
      render: (row: DoctorCommission) => formatCurrency(row.commissionAmount),
    },
    {
      key: 'status',
      label: 'Status',
      render: (row: DoctorCommission) => (
        <Badge variant={statusVariant(row.status)}>{row.status}</Badge>
      ),
    },
    {
      key: 'createdAt',
      label: 'Date',
      render: (row: DoctorCommission) => formatDate(row.createdAt),
    },
  ];

  if (doctorLoading) {
    return (
      <div className="doctor-commissions__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="doctor-commissions">
      <div className="doctor-commissions__header">
        <div>
          <Button variant="ghost" onClick={() => navigate('/doctors')}>
            &larr; Back to Doctors
          </Button>
          <h1 className="doctor-commissions__title">
            Commissions &mdash; {doctor?.name ?? 'Doctor'}
          </h1>
        </div>
        <Button variant="primary" onClick={() => setShowPayModal(true)}>
          Pay Commission
        </Button>
      </div>

      {doctor && (
        <div className="doctor-commissions__summary">
          <Card>
            <CardBody>
              <div className="doctor-commissions__stat">
                <span className="doctor-commissions__stat-label">Pending Commission</span>
                <span className="doctor-commissions__stat-value doctor-commissions__stat-value--pending">
                  {formatCurrency(doctor.pendingCommission)}
                </span>
              </div>
            </CardBody>
          </Card>
          <Card>
            <CardBody>
              <div className="doctor-commissions__stat">
                <span className="doctor-commissions__stat-label">Commission Type</span>
                <span className="doctor-commissions__stat-value">
                  {doctor.commissionType === 'PERCENTAGE'
                    ? `${doctor.commissionValue}%`
                    : formatCurrency(doctor.commissionValue)}
                </span>
              </div>
            </CardBody>
          </Card>
        </div>
      )}

      <Card>
        <CardHeader>
          <h2 className="doctor-commissions__section-title">Commission History</h2>
        </CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={commissions as unknown as Record<string, unknown>[]}
            loading={commissionsLoading}
            emptyMessage="No commissions found"
            rowKey={(row) => (row as unknown as DoctorCommission).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>

      <Modal
        isOpen={showPayModal}
        onClose={() => setShowPayModal(false)}
        title="Pay Commission"
        footer={
          <div className="doctor-commissions__modal-footer">
            <Button variant="outline" onClick={() => setShowPayModal(false)}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handlePay} loading={paying}>
              Record Payment
            </Button>
          </div>
        }
      >
        {payError && <Alert type="error" onClose={() => setPayError(null)}>{payError}</Alert>}
        <div className="doctor-commissions__modal-form">
          <Input
            label="Amount *"
            type="number"
            min="0"
            step="0.01"
            value={payAmount}
            onChange={(e) => setPayAmount(e.target.value)}
            fullWidth
          />
          <Input
            label="Payment Date *"
            type="date"
            value={paymentDate}
            onChange={(e) => setPaymentDate(e.target.value)}
            fullWidth
          />
          <Select
            label="Payment Method *"
            options={PAYMENT_METHOD_OPTIONS}
            value={paymentMethod}
            onChange={(e) => setPaymentMethod(e.target.value)}
            fullWidth
          />
          <Input
            label="Reference"
            value={paymentRef}
            onChange={(e) => setPaymentRef(e.target.value)}
            placeholder="Transaction ID, cheque number, etc."
            fullWidth
          />
        </div>
      </Modal>
    </div>
  );
}
