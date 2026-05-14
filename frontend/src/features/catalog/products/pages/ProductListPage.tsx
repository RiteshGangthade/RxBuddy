import { useState, useCallback } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Card, CardBody, Button, Badge, Input, Select } from '../../../../shared/components/ui';
import { DataTable, Pagination } from '../../../../shared/components/data-display';
import { Alert } from '../../../../shared/components/feedback';
import { formatCurrency } from '../../../../shared/utils/formatters';
import { useGetProductsQuery, useDeleteProductMutation, type Product } from '../productApi';
import './ProductListPage.css';

const DRUG_SCHEDULE_OPTIONS = [
  { value: '', label: 'All Schedules' },
  { value: 'OTC', label: 'OTC' },
  { value: 'H', label: 'Schedule H' },
  { value: 'H1', label: 'Schedule H1' },
  { value: 'X', label: 'Schedule X' },
];

const PAGE_SIZE = 15;

export default function ProductListPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [drugSchedule, setDrugSchedule] = useState('');
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const { data: response, isLoading, error } = useGetProductsQuery({
    page,
    size: PAGE_SIZE,
    search: debouncedSearch || undefined,
    drugSchedule: drugSchedule || undefined,
  });

  const [deleteProduct, { isLoading: deleting }] = useDeleteProductMutation();

  const products = response?.data?.content ?? [];
  const totalPages = response?.data?.totalPages ?? 0;

  // Debounced search
  const handleSearchChange = useCallback((e: React.ChangeEvent<HTMLInputElement>) => {
    const value = e.target.value;
    setSearch(value);
    setPage(0);
    const timeout = setTimeout(() => setDebouncedSearch(value), 400);
    return () => clearTimeout(timeout);
  }, []);

  const handleDelete = async (id: number) => {
    if (!window.confirm('Are you sure you want to delete this product?')) return;
    setDeleteError(null);
    try {
      await deleteProduct(id).unwrap();
    } catch {
      setDeleteError('Failed to delete product. It may be referenced in bills.');
    }
  };

  const getMrp = (product: Product) => {
    const mrp = product.prices?.find((p) => p.priceType === 'MRP');
    return mrp ? mrp.price : null;
  };

  const getSellingPrice = (product: Product) => {
    const retail = product.prices?.find((p) => p.priceType === 'RETAIL');
    return retail ? retail.price : getMrp(product);
  };

  const scheduleVariant = (schedule: string | null): 'default' | 'primary' | 'success' | 'warning' | 'danger' => {
    switch (schedule) {
      case 'X': return 'danger';
      case 'H1': return 'warning';
      case 'H': return 'primary';
      default: return 'success';
    }
  };

  const columns = [
    {
      key: 'name',
      label: 'Name',
      render: (row: Product) => (
        <div className="product-list__name-cell">
          <span className="product-list__product-name">{row.name}</span>
          {row.genericName && (
            <span className="product-list__generic-name">{row.genericName}</span>
          )}
        </div>
      ),
    },
    { key: 'manufacturer', label: 'Manufacturer', render: (row: Product) => row.manufacturer ?? '-' },
    { key: 'categoryName', label: 'Category', render: (row: Product) => row.categoryName ?? '-' },
    {
      key: 'mrp',
      label: 'MRP',
      render: (row: Product) => {
        const mrp = getMrp(row);
        return mrp !== null ? formatCurrency(mrp) : '-';
      },
    },
    {
      key: 'sellingPrice',
      label: 'Selling Price',
      render: (row: Product) => {
        const price = getSellingPrice(row);
        return price !== null ? formatCurrency(price) : '-';
      },
    },
    {
      key: 'stock',
      label: 'Stock',
      render: (row: Product) => (
        <span className={row.currentStock <= row.reorderLevel ? 'product-list__low-stock' : ''}>
          {row.currentStock} {row.unit}
          {row.currentStock <= row.reorderLevel && (
            <Badge variant="danger">Low</Badge>
          )}
        </span>
      ),
    },
    {
      key: 'drugSchedule',
      label: 'Schedule',
      render: (row: Product) => (
        row.drugSchedule
          ? <Badge variant={scheduleVariant(row.drugSchedule)}>{row.drugSchedule}</Badge>
          : '-'
      ),
    },
    {
      key: 'status',
      label: 'Status',
      render: (row: Product) => (
        <Badge variant={row.active ? 'success' : 'default'}>
          {row.active ? 'Active' : 'Inactive'}
        </Badge>
      ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: Product) => (
        <div className="product-list__actions">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => navigate(`/products/${row.id}/edit`)}
          >
            Edit
          </Button>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => handleDelete(row.id)}
            disabled={deleting}
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div className="product-list">
      <div className="product-list__header">
        <h1 className="product-list__title">Products</h1>
        <div className="product-list__header-actions">
          <Button variant="outline" onClick={() => navigate('/categories')}>Categories</Button>
          <Link to="/products/new">
            <Button variant="primary">Add Product</Button>
          </Link>
        </div>
      </div>

      {deleteError && (
        <Alert type="error" onClose={() => setDeleteError(null)}>{deleteError}</Alert>
      )}

      <Card className="product-list__filters">
        <CardBody>
          <div className="product-list__filter-row">
            <Input
              placeholder="Search products..."
              value={search}
              onChange={handleSearchChange}
              fullWidth
            />
            <Select
              options={DRUG_SCHEDULE_OPTIONS}
              value={drugSchedule}
              onChange={(e) => {
                setDrugSchedule(e.target.value);
                setPage(0);
              }}
            />
          </div>
        </CardBody>
      </Card>

      {error && <Alert type="error">Failed to load products.</Alert>}

      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={products as unknown as Record<string, unknown>[]}
            loading={isLoading}
            emptyMessage="No products found"
            rowKey={(row) => (row as unknown as Product).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>
    </div>
  );
}
