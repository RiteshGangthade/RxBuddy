import { useState } from 'react';
import { Card, CardBody, Badge } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Alert } from '../../../shared/components/feedback';
import { formatCurrency, formatDate } from '../../../shared/utils/formatters';
import { useGetCreditNotesQuery, type CreditNote } from '../returnApi';
import './CreditNotesPage.css';

const PAGE_SIZE = 15;

export default function CreditNotesPage() {
  const [page, setPage] = useState(0);

  const { data: response, isLoading, error } = useGetCreditNotesQuery({ page, size: PAGE_SIZE });

  const notes = response?.data?.content ?? [];
  const totalPages = response?.data?.totalPages ?? 0;

  const statusVariant = (s: string): 'default' | 'success' | 'warning' | 'danger' => {
    switch (s) {
      case 'ACTIVE': return 'success';
      case 'USED': return 'default';
      case 'EXPIRED': return 'danger';
      default: return 'default';
    }
  };

  const columns = [
    { key: 'noteNumber', label: 'Note #', render: (row: CreditNote) => row.noteNumber },
    { key: 'type', label: 'Type', render: (row: CreditNote) => row.type },
    { key: 'amount', label: 'Amount', render: (row: CreditNote) => formatCurrency(row.amount) },
    { key: 'customerName', label: 'Customer', render: (row: CreditNote) => row.customerName ?? '-' },
    {
      key: 'status',
      label: 'Status',
      render: (row: CreditNote) => <Badge variant={statusVariant(row.status)}>{row.status}</Badge>,
    },
    { key: 'createdAt', label: 'Date', render: (row: CreditNote) => formatDate(row.createdAt) },
  ];

  return (
    <div className="credit-notes">
      <h1 className="credit-notes__title">Credit Notes</h1>

      {error && <Alert type="error">Failed to load credit notes.</Alert>}

      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={notes as unknown as Record<string, unknown>[]}
            loading={isLoading}
            emptyMessage="No credit notes found"
            rowKey={(row) => (row as unknown as CreditNote).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>
    </div>
  );
}
