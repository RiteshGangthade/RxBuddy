import { useState } from 'react';
import { Card, CardBody, Button, Badge, Input, Select, Modal } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Alert } from '../../../shared/components/feedback';
import { formatDateTime } from '../../../shared/utils/formatters';
import {
  useGetStockQuery,
  useGetStockMovementsQuery,
  useAdjustStockMutation,
  type StockItem,
  type StockMovement,
} from '../inventoryApi';
import { useLazySearchProductsQuery } from '../../catalog/products/productApi';
import './InventoryPage.css';

const PAGE_SIZE = 15;

type Tab = 'stock' | 'movements';

const MOVEMENT_TYPE_OPTIONS = [
  { value: '', label: 'All Types' },
  { value: 'IN', label: 'Stock In' },
  { value: 'OUT', label: 'Stock Out' },
  { value: 'ADJUSTMENT', label: 'Adjustment' },
];

const ADJUSTMENT_TYPES = [
  { value: 'IN', label: 'Stock In' },
  { value: 'OUT', label: 'Stock Out' },
  { value: 'ADJUSTMENT', label: 'Adjustment' },
];

export default function InventoryPage() {
  const [tab, setTab] = useState<Tab>('stock');

  // Stock tab
  const [stockPage, setStockPage] = useState(0);
  const [stockSearch, setStockSearch] = useState('');
  const [debouncedStockSearch, setDebouncedStockSearch] = useState('');

  // Movements tab
  const [movPage, setMovPage] = useState(0);
  const [movType, setMovType] = useState('');

  // Adjustment modal
  const [showAdjust, setShowAdjust] = useState(false);
  const [adjProductId, setAdjProductId] = useState('');
  const [adjProductName, setAdjProductName] = useState('');
  const [showProductDropdown, setShowProductDropdown] = useState(false);
  const [adjQuantity, setAdjQuantity] = useState('');
  const [adjType, setAdjType] = useState('IN');
  const [adjReason, setAdjReason] = useState('');
  const [adjError, setAdjError] = useState<string | null>(null);

  const {
    data: stockRes,
    isLoading: stockLoading,
    error: stockError,
  } = useGetStockQuery({
    page: stockPage,
    size: PAGE_SIZE,
    search: debouncedStockSearch || undefined,
  });

  const {
    data: movRes,
    isLoading: movLoading,
    error: movError,
  } = useGetStockMovementsQuery(
    { page: movPage, size: PAGE_SIZE, movementType: movType || undefined },
    { skip: tab !== 'movements' }
  );

  const [adjustStock, { isLoading: adjusting }] = useAdjustStockMutation();
  const [searchProducts, { data: productSearchRes }] = useLazySearchProductsQuery();
  const productSearchResults = productSearchRes?.data?.content ?? [];

  const stockItems = stockRes?.data?.content ?? [];
  const stockTotalPages = stockRes?.data?.totalPages ?? 0;
  const movements = movRes?.data?.content ?? [];
  const movTotalPages = movRes?.data?.totalPages ?? 0;

  const handleStockSearch = (e: React.ChangeEvent<HTMLInputElement>) => {
    setStockSearch(e.target.value);
    setStockPage(0);
    setTimeout(() => setDebouncedStockSearch(e.target.value), 400);
  };

  const handleAdjust = async () => {
    setAdjError(null);
    if (!adjProductId || !adjQuantity || Number(adjQuantity) <= 0) {
      setAdjError('Product ID and a positive quantity are required.');
      return;
    }
    if (!adjReason.trim()) {
      setAdjError('Reason is required.');
      return;
    }
    try {
      await adjustStock({
        productId: Number(adjProductId),
        quantity: Number(adjQuantity),
        movementType: adjType as 'IN' | 'OUT' | 'ADJUSTMENT',
        reason: adjReason.trim(),
      }).unwrap();
      setShowAdjust(false);
      resetAdjustForm();
    } catch {
      setAdjError('Failed to adjust stock.');
    }
  };

  const resetAdjustForm = () => {
    setAdjProductId('');
    setAdjProductName('');
    setShowProductDropdown(false);
    setAdjQuantity('');
    setAdjType('IN');
    setAdjReason('');
    setAdjError(null);
  };

  const handleProductSearch = (value: string) => {
    setAdjProductName(value);
    setAdjProductId('');
    if (value.trim().length >= 2) {
      searchProducts(value.trim());
      setShowProductDropdown(true);
    } else {
      setShowProductDropdown(false);
    }
  };

  const selectProduct = (id: number, name: string) => {
    setAdjProductId(String(id));
    setAdjProductName(name);
    setShowProductDropdown(false);
  };

  const openAdjustForProduct = (productId: number, productName?: string) => {
    resetAdjustForm();
    setAdjProductId(String(productId));
    setAdjProductName(productName || `Product #${productId}`);
    setShowAdjust(true);
  };

  const movementVariant = (type: string): 'success' | 'danger' | 'warning' => {
    switch (type) {
      case 'IN': return 'success';
      case 'OUT': return 'danger';
      default: return 'warning';
    }
  };

  const stockColumns = [
    {
      key: 'productName',
      label: 'Product',
      render: (row: StockItem) => (
        <span className="inventory__product-name">{row.productName}</span>
      ),
    },
    { key: 'barcode', label: 'Barcode', render: (row: StockItem) => row.barcode ?? '-' },
    {
      key: 'quantity',
      label: 'Quantity',
      render: (row: StockItem) => (
        <span>{row.quantity} {row.unit}</span>
      ),
    },
    {
      key: 'reorderLevel',
      label: 'Reorder Level',
      render: (row: StockItem) => String(row.reorderLevel),
    },
    {
      key: 'status',
      label: 'Status',
      render: (row: StockItem) =>
        row.quantity <= row.reorderLevel ? (
          <Badge variant="danger">Low Stock</Badge>
        ) : (
          <Badge variant="success">In Stock</Badge>
        ),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: StockItem) => (
        <Button variant="ghost" size="sm" onClick={() => openAdjustForProduct(row.productId, row.productName)}>
          Adjust
        </Button>
      ),
    },
  ];

  const movementColumns = [
    {
      key: 'createdAt',
      label: 'Date',
      render: (row: StockMovement) => formatDateTime(row.createdAt),
    },
    {
      key: 'productName',
      label: 'Product',
      render: (row: StockMovement) => row.productName,
    },
    {
      key: 'movementType',
      label: 'Type',
      render: (row: StockMovement) => (
        <Badge variant={movementVariant(row.movementType)}>{row.movementType}</Badge>
      ),
    },
    {
      key: 'quantity',
      label: 'Quantity',
      render: (row: StockMovement) => String(row.quantity),
    },
    {
      key: 'reason',
      label: 'Reason',
      render: (row: StockMovement) => row.reason ?? '-',
    },
    {
      key: 'referenceType',
      label: 'Reference',
      render: (row: StockMovement) =>
        row.referenceType ? `${row.referenceType}${row.referenceId ? ` #${row.referenceId}` : ''}` : '-',
    },
  ];

  return (
    <div className="inventory">
      <div className="inventory__header">
        <h1 className="inventory__title">Inventory</h1>
        <Button variant="primary" onClick={() => { resetAdjustForm(); setShowAdjust(true); }}>
          Adjust Stock
        </Button>
      </div>

      {/* Tabs */}
      <div className="inventory__tabs">
        <button
          className={`inventory__tab ${tab === 'stock' ? 'inventory__tab--active' : ''}`}
          onClick={() => setTab('stock')}
        >
          Stock Levels
        </button>
        <button
          className={`inventory__tab ${tab === 'movements' ? 'inventory__tab--active' : ''}`}
          onClick={() => setTab('movements')}
        >
          Stock Movements
        </button>
      </div>

      {/* Stock Tab */}
      {tab === 'stock' && (
        <>
          <Card className="inventory__filter-card">
            <CardBody>
              <Input
                placeholder="Search by product name..."
                value={stockSearch}
                onChange={handleStockSearch}
                fullWidth
              />
            </CardBody>
          </Card>

          {stockError && <Alert type="error">Failed to load stock data.</Alert>}

          <Card>
            <CardBody>
              <DataTable<Record<string, unknown>>
                columns={stockColumns as never}
                data={stockItems as unknown as Record<string, unknown>[]}
                loading={stockLoading}
                emptyMessage="No stock records found"
                rowKey={(row) => (row as unknown as StockItem).id}
              />
              <Pagination page={stockPage} totalPages={stockTotalPages} onPageChange={setStockPage} />
            </CardBody>
          </Card>
        </>
      )}

      {/* Movements Tab */}
      {tab === 'movements' && (
        <>
          <Card className="inventory__filter-card">
            <CardBody>
              <Select
                options={MOVEMENT_TYPE_OPTIONS}
                value={movType}
                onChange={(e) => { setMovType(e.target.value); setMovPage(0); }}
              />
            </CardBody>
          </Card>

          {movError && <Alert type="error">Failed to load stock movements.</Alert>}

          <Card>
            <CardBody>
              <DataTable<Record<string, unknown>>
                columns={movementColumns as never}
                data={movements as unknown as Record<string, unknown>[]}
                loading={movLoading}
                emptyMessage="No stock movements found"
                rowKey={(row) => (row as unknown as StockMovement).id}
              />
              <Pagination page={movPage} totalPages={movTotalPages} onPageChange={setMovPage} />
            </CardBody>
          </Card>
        </>
      )}

      {/* Adjust Stock Modal */}
      <Modal
        isOpen={showAdjust}
        onClose={() => setShowAdjust(false)}
        title="Adjust Stock"
        size="sm"
        footer={
          <div className="inventory__modal-footer">
            <Button variant="outline" onClick={() => setShowAdjust(false)}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handleAdjust} loading={adjusting}>
              Submit
            </Button>
          </div>
        }
      >
        <div className="inventory__adjust-form">
          {adjError && <Alert type="error">{adjError}</Alert>}
          <div className="inventory__product-search-wrapper">
            <Input
              label="Product"
              placeholder="Type to search product by name..."
              value={adjProductName}
              onChange={(e) => handleProductSearch(e.target.value)}
              fullWidth
            />
            {showProductDropdown && productSearchResults.length > 0 && (
              <div className="inventory__product-dropdown">
                {productSearchResults.map((p) => (
                  <div
                    key={p.id}
                    className="inventory__product-option"
                    onClick={() => selectProduct(p.id, p.name)}
                  >
                    <span className="inventory__product-option-name">{p.name}</span>
                    <span className="inventory__product-option-meta">
                      {p.manufacturer ? `${p.manufacturer} · ` : ''}{p.barcode || ''}
                    </span>
                  </div>
                ))}
              </div>
            )}
            {showProductDropdown && productSearchResults.length === 0 && (
              <div className="inventory__product-dropdown">
                <div className="inventory__product-option inventory__product-option--empty">
                  No products found
                </div>
              </div>
            )}
            {adjProductId && (
              <span className="inventory__product-selected">
                Selected: ID #{adjProductId}
              </span>
            )}
          </div>
          <Input
            label="Quantity"
            type="number"
            min="1"
            value={adjQuantity}
            onChange={(e) => setAdjQuantity(e.target.value)}
            fullWidth
          />
          <Select
            label="Movement Type"
            options={ADJUSTMENT_TYPES}
            value={adjType}
            onChange={(e) => setAdjType(e.target.value)}
            fullWidth
          />
          <Input
            label="Reason *"
            value={adjReason}
            onChange={(e) => setAdjReason(e.target.value)}
            placeholder="Reason for adjustment"
            fullWidth
          />
        </div>
      </Modal>
    </div>
  );
}
