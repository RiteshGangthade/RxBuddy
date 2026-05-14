import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Card, CardBody, Button, Badge, Input, Select } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Alert, Spinner } from '../../../shared/components/feedback';
import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters';
import { useGetBillsQuery, useGetTodaySummaryQuery, type Bill } from '../billingApi';
import './BillListPage.css';

const PAGE_SIZE = 15;

const STATUS_OPTIONS = [
  { value: '', label: 'All Statuses' },
  { value: 'PAID', label: 'Paid' },
  { value: 'PARTIAL', label: 'Partial' },
  { value: 'UNPAID', label: 'Unpaid' },
  { value: 'CANCELLED', label: 'Cancelled' },
  { value: 'DRAFT', label: 'Draft' },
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

export default function BillListPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');

  const { data: summaryRes, isLoading: summaryLoading } = useGetTodaySummaryQuery();
  const { data: billsRes, isLoading: billsLoading, error: billsError } = useGetBillsQuery({
    page,
    size: PAGE_SIZE,
    status: status || undefined,
    startDate: startDate || undefined,
    endDate: endDate || undefined,
  });

  const summary = summaryRes?.data;
  const bills = billsRes?.data?.content ?? [];
  const totalPages = billsRes?.data?.totalPages ?? 0;

  const columns = [
    {
      key: 'billNumber',
      label: 'Bill #',
      render: (row: Bill) => (
        <Link
          to={row.status === 'DRAFT' ? `/billing/pos?draft=${row.id}` : `/billing/${row.id}`}
          className="bill-list__bill-link"
        >
          {row.billNumber}
        </Link>
      ),
    },
    {
      key: 'createdAt',
      label: 'Date',
      render: (row: Bill) => formatDateTime(row.createdAt),
    },
    {
      key: 'customerName',
      label: 'Customer',
      render: (row: Bill) => row.customerName ?? 'Walk-in',
    },
    {
      key: 'totalAmount',
      label: 'Total',
      render: (row: Bill) => formatCurrency(row.totalAmount),
    },
    {
      key: 'paidAmount',
      label: 'Paid',
      render: (row: Bill) => formatCurrency(row.paidAmount),
    },
    {
      key: 'balanceAmount',
      label: 'Balance',
      render: (row: Bill) => (
        <span className={row.balanceAmount > 0 ? 'bill-list__balance--due' : ''}>
          {formatCurrency(row.balanceAmount)}
        </span>
      ),
    },
    {
      key: 'status',
      label: 'Status',
      render: (row: Bill) => (
        <Badge variant={statusVariant(row.status)}>{row.status}</Badge>
      ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: Bill) => (
        <div className="bill-list__actions">
          {row.status === 'DRAFT' ? (
            <Button variant="primary" size="sm" onClick={() => navigate(`/billing/pos?draft=${row.id}`)}>
              Continue
            </Button>
          ) : (
            <Button variant="ghost" size="sm" onClick={() => navigate(`/billing/${row.id}`)}>
              View
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="bill-list">
      <div className="bill-list__header">
        <h1 className="bill-list__title">Billing</h1>
        <Link to="/billing/pos">
          <Button variant="primary">New Bill</Button>
        </Link>
      </div>

      {/* Today's Summary */}
      <div className="bill-list__summary">
        {summaryLoading ? (
          <div className="bill-list__summary-loading"><Spinner size="sm" /></div>
        ) : (
          <>
            <Card className="bill-list__summary-card">
              <CardBody>
                <div className="bill-list__summary-label">Today's Sales</div>
                <div className="bill-list__summary-value">
                  {formatCurrency(summary?.totalSales ?? 0)}
                </div>
              </CardBody>
            </Card>
            <Card className="bill-list__summary-card">
              <CardBody>
                <div className="bill-list__summary-label">Bills</div>
                <div className="bill-list__summary-value">{summary?.totalBills ?? 0}</div>
              </CardBody>
            </Card>
            <Card className="bill-list__summary-card">
              <CardBody>
                <div className="bill-list__summary-label">Cash</div>
                <div className="bill-list__summary-value">
                  {formatCurrency(summary?.totalCash ?? 0)}
                </div>
              </CardBody>
            </Card>
            <Card className="bill-list__summary-card">
              <CardBody>
                <div className="bill-list__summary-label">UPI</div>
                <div className="bill-list__summary-value">
                  {formatCurrency(summary?.totalUpi ?? 0)}
                </div>
              </CardBody>
            </Card>
          </>
        )}
      </div>

      {/* Filters */}
      <Card className="bill-list__filters">
        <CardBody>
          <div className="bill-list__filter-row">
            <Select
              options={STATUS_OPTIONS}
              value={status}
              onChange={(e) => { setStatus(e.target.value); setPage(0); }}
            />
            <Input
              type="date"
              label="From"
              value={startDate}
              onChange={(e) => { setStartDate(e.target.value); setPage(0); }}
            />
            <Input
              type="date"
              label="To"
              value={endDate}
              onChange={(e) => { setEndDate(e.target.value); setPage(0); }}
            />
          </div>
        </CardBody>
      </Card>

      {billsError && <Alert type="error">Failed to load bills.</Alert>}

      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={bills as unknown as Record<string, unknown>[]}
            loading={billsLoading}
            emptyMessage="No bills found"
            rowKey={(row) => (row as unknown as Bill).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>
    </div>
  );
}
