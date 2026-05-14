import { useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useGetTenantsQuery, useToggleTenantActiveMutation } from '../tenantApi';
import type { Tenant } from '../tenantApi';
import { Card, CardHeader, CardBody, Button, Input, Badge } from '../../../../shared/components/ui';
import { DataTable, Pagination } from '../../../../shared/components/data-display';
import { Alert } from '../../../../shared/components/feedback/Alert';
import { DEFAULT_PAGE_SIZE } from '../../../../shared/utils/constants';
import './TenantsListPage.css';

export default function TenantsListPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [searchInput, setSearchInput] = useState('');

  const { data: response, isLoading, error } = useGetTenantsQuery({
    page,
    size: DEFAULT_PAGE_SIZE,
    search: search || undefined,
  });

  const [toggleActive, { isLoading: toggling }] = useToggleTenantActiveMutation();

  const tenants = response?.data?.content ?? [];
  const totalPages = response?.data?.totalPages ?? 0;

  const handleSearch = useCallback(() => {
    setSearch(searchInput);
    setPage(0);
  }, [searchInput]);

  const handleSearchKeyDown = useCallback(
    (e: React.KeyboardEvent) => {
      if (e.key === 'Enter') handleSearch();
    },
    [handleSearch]
  );

  const handleToggleActive = useCallback(
    async (e: React.MouseEvent, id: number) => {
      e.stopPropagation();
      try {
        await toggleActive(id).unwrap();
      } catch {
        // Error handled by RTK Query
      }
    },
    [toggleActive]
  );

  const columns = [
    { key: 'name', label: 'Name' },
    { key: 'ownerName', label: 'Owner' },
    { key: 'phone', label: 'Phone' },
    { key: 'email', label: 'Email', render: (row: Tenant) => row.email || '-' },
    {
      key: 'active',
      label: 'Status',
      render: (row: Tenant) => (
        <Badge variant={row.isActive ? 'success' : 'danger'}>
          {row.isActive ? 'Active' : 'Inactive'}
        </Badge>
      ),
    },
    {
      key: 'planName',
      label: 'Plan',
      render: (row: Tenant) => row.planName || '-',
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: Tenant) => (
        <div className="tenants-list__actions">
          <Button
            variant="ghost"
            size="sm"
            onClick={(e) => {
              e.stopPropagation();
              navigate(`/tenants/${row.id}`);
            }}
          >
            View
          </Button>
          <Button
            variant="ghost"
            size="sm"
            onClick={(e) => {
              e.stopPropagation();
              navigate(`/tenants/${row.id}/edit`);
            }}
          >
            Edit
          </Button>
          <Button
            variant={row.isActive ? 'danger' : 'secondary'}
            size="sm"
            loading={toggling}
            onClick={(e) => handleToggleActive(e, row.id)}
          >
            {row.isActive ? 'Deactivate' : 'Activate'}
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div className="tenants-list">
      <div className="tenants-list__header">
        <h1 className="tenants-list__title">Tenants</h1>
        <Button onClick={() => navigate('/tenants/new')}>Add Tenant</Button>
      </div>

      <Card>
        <CardHeader>
          <div className="tenants-list__toolbar">
            <div className="tenants-list__search">
              <Input
                placeholder="Search tenants..."
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                onKeyDown={handleSearchKeyDown}
              />
              <Button variant="outline" onClick={handleSearch}>
                Search
              </Button>
              {search && (
                <Button
                  variant="ghost"
                  onClick={() => {
                    setSearch('');
                    setSearchInput('');
                    setPage(0);
                  }}
                >
                  Clear
                </Button>
              )}
            </div>
          </div>
        </CardHeader>
        <CardBody className="tenants-list__body">
          {error && (
            <Alert type="error">Failed to load tenants. Please try again.</Alert>
          )}

          <DataTable<Tenant & Record<string, unknown>>
            columns={columns}
            data={tenants as (Tenant & Record<string, unknown>)[]}
            loading={isLoading}
            emptyMessage="No tenants found"
            rowKey={(row) => row.id}
          />

          <Pagination
            page={page}
            totalPages={totalPages}
            onPageChange={setPage}
            className="tenants-list__pagination"
          />
        </CardBody>
      </Card>
    </div>
  );
}
