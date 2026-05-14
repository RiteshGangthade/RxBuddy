import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Card, CardBody, Button, Badge } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Alert } from '../../../shared/components/feedback';
import { formatCurrency } from '../../../shared/utils/formatters';
import { useGetDoctorsQuery, useDeleteDoctorMutation, type Doctor } from '../doctorApi';
import './DoctorListPage.css';

const PAGE_SIZE = 15;

export default function DoctorListPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const { data: response, isLoading, error } = useGetDoctorsQuery({ page, size: PAGE_SIZE });
  const [deleteDoctor, { isLoading: deleting }] = useDeleteDoctorMutation();

  const doctors = response?.data?.content ?? [];
  const totalPages = response?.data?.totalPages ?? 0;

  const handleDelete = async (id: number) => {
    if (!window.confirm('Are you sure you want to delete this doctor?')) return;
    setDeleteError(null);
    try {
      await deleteDoctor(id).unwrap();
    } catch {
      setDeleteError('Failed to delete doctor.');
    }
  };

  const columns = [
    {
      key: 'name',
      label: 'Name',
      render: (row: Doctor) => (
        <div className="doctor-list__name-cell">
          <span className="doctor-list__doctor-name">{row.name}</span>
          {row.registrationNumber && (
            <span className="doctor-list__reg-num">Reg: {row.registrationNumber}</span>
          )}
        </div>
      ),
    },
    { key: 'specialization', label: 'Specialization', render: (row: Doctor) => row.specialization ?? '-' },
    { key: 'phone', label: 'Phone', render: (row: Doctor) => row.phone },
    {
      key: 'commission',
      label: 'Commission',
      render: (row: Doctor) => (
        <Badge variant="primary">
          {row.commissionType === 'PERCENTAGE' ? `${row.commissionValue}%` : formatCurrency(row.commissionValue)}
        </Badge>
      ),
    },
    {
      key: 'pendingCommission',
      label: 'Pending Commission',
      render: (row: Doctor) => (
        <span className={row.pendingCommission > 0 ? 'doctor-list__pending' : ''}>
          {formatCurrency(row.pendingCommission)}
        </span>
      ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: Doctor) => (
        <div className="doctor-list__actions">
          <Button variant="outline" size="sm" onClick={() => navigate(`/doctors/${row.id}/wallet`)}>
            Wallet
          </Button>
          <Button variant="ghost" size="sm" onClick={() => navigate(`/doctors/${row.id}/edit`)}>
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
    <div className="doctor-list">
      <div className="doctor-list__header">
        <h1 className="doctor-list__title">Doctors</h1>
        <Link to="/doctors/new">
          <Button variant="primary">Add Doctor</Button>
        </Link>
      </div>

      {deleteError && (
        <Alert type="error" onClose={() => setDeleteError(null)}>{deleteError}</Alert>
      )}
      {error && <Alert type="error">Failed to load doctors.</Alert>}

      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={doctors as unknown as Record<string, unknown>[]}
            loading={isLoading}
            emptyMessage="No doctors found"
            rowKey={(row) => (row as unknown as Doctor).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>
    </div>
  );
}
