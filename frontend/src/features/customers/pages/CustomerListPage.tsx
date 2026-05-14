import { useState, useCallback } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Card, CardBody, Button, Badge, Input } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Alert } from '../../../shared/components/feedback';
import { formatCurrency } from '../../../shared/utils/formatters';
import { useGetCustomersQuery, useDeleteCustomerMutation, type Customer } from '../customerApi';
import './CustomerListPage.css';

const PAGE_SIZE = 15;

export default function CustomerListPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const { data: response, isLoading, error } = useGetCustomersQuery({
    page,
    size: PAGE_SIZE,
    search: debouncedSearch || undefined,
  });

  const [deleteCustomer, { isLoading: deleting }] = useDeleteCustomerMutation();

  const customers = response?.data?.content ?? [];
  const totalPages = response?.data?.totalPages ?? 0;

  const handleSearchChange = useCallback((e: React.ChangeEvent<HTMLInputElement>) => {
    const value = e.target.value;
    setSearch(value);
    setPage(0);
    const timeout = setTimeout(() => setDebouncedSearch(value), 400);
    return () => clearTimeout(timeout);
  }, []);

  const handleDelete = async (id: number) => {
    if (!window.confirm('Are you sure you want to delete this customer?')) return;
    setDeleteError(null);
    try {
      await deleteCustomer(id).unwrap();
    } catch {
      setDeleteError('Failed to delete customer.');
    }
  };

  const typeVariant = (type: string): 'default' | 'primary' | 'success' | 'warning' | 'danger' => {
    switch (type) {
      case 'VIP': return 'warning';
      case 'WHOLESALE': return 'primary';
      default: return 'default';
    }
  };

  const columns = [
    {
      key: 'name',
      label: 'Name',
      render: (row: Customer) => <span className="customer-list__name">{row.name}</span>,
    },
    { key: 'phone', label: 'Phone', render: (row: Customer) => row.phone },
    { key: 'email', label: 'Email', render: (row: Customer) => row.email ?? '-' },
    {
      key: 'customerType',
      label: 'Type',
      render: (row: Customer) => (
        <Badge variant={typeVariant(row.customerType)}>{row.customerType}</Badge>
      ),
    },
    {
      key: 'walletBalance',
      label: 'Wallet',
      render: (row: Customer) => (
        <span className="customer-list__wallet font-mono">
          {formatCurrency(row.walletBalance ?? 0)}
        </span>
      ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: Customer) => (
        <div className="customer-list__actions">
          <Button variant="outline" size="sm" onClick={() => navigate(`/customers/${row.id}/wallet`)}>
            Wallet
          </Button>
          <Button variant="ghost" size="sm" onClick={() => navigate(`/customers/${row.id}/edit`)}>
            Edit
          </Button>
          <Button variant="ghost" size="sm" onClick={() => handleDelete(row.id)} disabled={deleting}>
            Delete
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div className="customer-list">
      <div className="customer-list__header">
        <h1 className="customer-list__title">Customers</h1>
        <Link to="/customers/new">
          <Button variant="primary">Add Customer</Button>
        </Link>
      </div>

      {deleteError && (
        <Alert type="error" onClose={() => setDeleteError(null)}>{deleteError}</Alert>
      )}

      <Card className="customer-list__filters">
        <CardBody>
          <Input
            placeholder="Search by name..."
            value={search}
            onChange={handleSearchChange}
            fullWidth
          />
        </CardBody>
      </Card>

      {error && <Alert type="error">Failed to load customers.</Alert>}

      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={customers as unknown as Record<string, unknown>[]}
            loading={isLoading}
            emptyMessage="No customers found"
            rowKey={(row) => (row as unknown as Customer).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>
    </div>
  );
}
