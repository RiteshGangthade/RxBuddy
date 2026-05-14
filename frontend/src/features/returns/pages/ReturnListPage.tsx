import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Card, CardBody, Button, Badge, Select } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Alert } from '../../../shared/components/feedback';
import { formatCurrency, formatDate } from '../../../shared/utils/formatters';
import {
  useGetReturnsQuery,
  useApproveReturnMutation,
  useRejectReturnMutation,
  type Return,
} from '../returnApi';
import './ReturnListPage.css';

const PAGE_SIZE = 15;

const STATUS_OPTIONS = [
  { value: 'ALL', label: 'All Status' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'REJECTED', label: 'Rejected' },
];

export default function ReturnListPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('ALL');
  const [actionError, setActionError] = useState<string | null>(null);

  const { data: response, isLoading, error } = useGetReturnsQuery({
    page,
    size: PAGE_SIZE,
    status: status !== 'ALL' ? status : undefined,
  });

  const [approveReturn, { isLoading: approving }] = useApproveReturnMutation();
  const [rejectReturn, { isLoading: rejecting }] = useRejectReturnMutation();

  const returns = response?.data?.content ?? [];
  const totalPages = response?.data?.totalPages ?? 0;

  const handleApprove = async (id: number) => {
    setActionError(null);
    try {
      await approveReturn(id).unwrap();
    } catch {
      setActionError('Failed to approve return.');
    }
  };

  const handleReject = async (id: number) => {
    if (!window.confirm('Are you sure you want to reject this return?')) return;
    setActionError(null);
    try {
      await rejectReturn(id).unwrap();
    } catch {
      setActionError('Failed to reject return.');
    }
  };

  const statusVariant = (s: string): 'default' | 'primary' | 'success' | 'warning' | 'danger' => {
    switch (s) {
      case 'COMPLETED': return 'success';
      case 'PENDING': return 'warning';
      case 'REJECTED': return 'danger';
      default: return 'default';
    }
  };

  const columns = [
    { key: 'returnNumber', label: 'Return #', render: (row: Return) => row.returnNumber },
    { key: 'createdAt', label: 'Date', render: (row: Return) => formatDate(row.createdAt) },
    {
      key: 'billNumber',
      label: 'Bill #',
      render: (row: Return) => (
        <Button variant="ghost" size="sm" onClick={() => navigate(`/billing/${row.billId}`)}>
          {row.billNumber}
        </Button>
      ),
    },
    { key: 'totalAmount', label: 'Total', render: (row: Return) => formatCurrency(row.totalAmount) },
    { key: 'refundAmount', label: 'Refund', render: (row: Return) => formatCurrency(row.refundAmount) },
    {
      key: 'status',
      label: 'Status',
      render: (row: Return) => <Badge variant={statusVariant(row.status)}>{row.status}</Badge>,
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: Return) => (
        <div className="return-list__actions">
          {row.status === 'PENDING' && (
            <>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => handleApprove(row.id)}
                disabled={approving}
              >
                Approve
              </Button>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => handleReject(row.id)}
                disabled={rejecting}
              >
                Reject
              </Button>
            </>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="return-list">
      <div className="return-list__header">
        <h1 className="return-list__title">Returns</h1>
        <Link to="/returns/new">
          <Button variant="primary">Create Return</Button>
        </Link>
      </div>

      {actionError && (
        <Alert type="error" onClose={() => setActionError(null)}>{actionError}</Alert>
      )}

      <Card className="return-list__filters">
        <CardBody>
          <Select
            options={STATUS_OPTIONS}
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
            }}
          />
        </CardBody>
      </Card>

      {error && <Alert type="error">Failed to load returns.</Alert>}

      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={returns as unknown as Record<string, unknown>[]}
            loading={isLoading}
            emptyMessage="No returns found"
            rowKey={(row) => (row as unknown as Return).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>
    </div>
  );
}
