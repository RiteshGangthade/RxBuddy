import { useState } from 'react';
import { Card, CardHeader, CardBody, Input, Badge } from '../../../shared/components/ui';
import { DataTable, Pagination } from '../../../shared/components/data-display';
import { Spinner, Alert } from '../../../shared/components/feedback';
import { formatCurrency, formatDate } from '../../../shared/utils/formatters';
import {
  useGetSalesReportQuery,
  useGetInventoryReportQuery,
  useGetGstReportQuery,
  useGetProfitReportQuery,
  useGetAuditReportQuery,
  type DailySales,
  type LowStockItem,
  type ExpiringItem,
  type HsnBreakdown,
  type TopProduct,
  type AuditEntry,
} from '../reportApi';
import './ReportsPage.css';

type Tab = 'sales' | 'inventory' | 'gst' | 'profit' | 'audit';

function getDefaultDates() {
  const end = new Date();
  const start = new Date();
  start.setDate(start.getDate() - 30);
  return {
    startDate: start.toISOString().split('T')[0],
    endDate: end.toISOString().split('T')[0],
  };
}

export default function ReportsPage() {
  const [activeTab, setActiveTab] = useState<Tab>('sales');
  const [startDate, setStartDate] = useState(getDefaultDates().startDate);
  const [endDate, setEndDate] = useState(getDefaultDates().endDate);

  const tabs: { key: Tab; label: string }[] = [
    { key: 'sales', label: 'Sales' },
    { key: 'inventory', label: 'Inventory' },
    { key: 'gst', label: 'GST' },
    { key: 'profit', label: 'Profit' },
    { key: 'audit', label: 'Audit' },
  ];

  const showDateRange = ['sales', 'gst', 'profit'].includes(activeTab);

  return (
    <div className="reports-page">
      <h1 className="reports-page__title">Reports</h1>

      <div className="reports-page__tabs">
        {tabs.map((tab) => (
          <button
            key={tab.key}
            className={`reports-page__tab ${activeTab === tab.key ? 'reports-page__tab--active' : ''}`}
            onClick={() => setActiveTab(tab.key)}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {showDateRange && (
        <Card className="reports-page__date-range">
          <CardBody>
            <div className="reports-page__date-row">
              <Input
                label="Start Date"
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
              />
              <Input
                label="End Date"
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
              />
            </div>
          </CardBody>
        </Card>
      )}

      {activeTab === 'sales' && <SalesTab startDate={startDate} endDate={endDate} />}
      {activeTab === 'inventory' && <InventoryTab />}
      {activeTab === 'gst' && <GstTab startDate={startDate} endDate={endDate} />}
      {activeTab === 'profit' && <ProfitTab startDate={startDate} endDate={endDate} />}
      {activeTab === 'audit' && <AuditTab />}
    </div>
  );
}

/* ── Sales Tab ── */

function SalesTab({ startDate, endDate }: { startDate: string; endDate: string }) {
  const { data: res, isLoading, error } = useGetSalesReportQuery({ startDate, endDate });
  const report = res?.data;

  if (isLoading) return <div className="reports-page__spinner"><Spinner size="lg" /></div>;
  if (error) return <Alert type="error">Failed to load sales report.</Alert>;
  if (!report) return null;

  const columns = [
    { key: 'date', label: 'Date', render: (row: DailySales) => formatDate(row.date) },
    { key: 'orders', label: 'Orders', render: (row: DailySales) => row.orders },
    { key: 'sales', label: 'Sales', render: (row: DailySales) => formatCurrency(row.sales) },
    { key: 'discount', label: 'Discount', render: (row: DailySales) => formatCurrency(row.discount) },
  ];

  return (
    <div className="reports-page__content">
      <div className="reports-page__summary-cards">
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Total Sales</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalSales)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Total Orders</span><span className="reports-page__stat-value">{report.summary.totalOrders}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Avg. Order Value</span><span className="reports-page__stat-value">{formatCurrency(report.summary.averageOrderValue)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Total Discount</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalDiscount)}</span></div></CardBody></Card>
      </div>
      <Card>
        <CardHeader><h2 className="reports-page__section-title">Daily Breakdown</h2></CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={report.dailyBreakdown as unknown as Record<string, unknown>[]}
            loading={false}
            emptyMessage="No data"
            rowKey={(_row, i) => i}
          />
        </CardBody>
      </Card>
    </div>
  );
}

/* ── Inventory Tab ── */

function InventoryTab() {
  const { data: res, isLoading, error } = useGetInventoryReportQuery();
  const report = res?.data;

  if (isLoading) return <div className="reports-page__spinner"><Spinner size="lg" /></div>;
  if (error) return <Alert type="error">Failed to load inventory report.</Alert>;
  if (!report) return null;

  const lowStockColumns = [
    { key: 'productName', label: 'Product', render: (row: LowStockItem) => row.productName },
    { key: 'currentStock', label: 'Current Stock', render: (row: LowStockItem) => `${row.currentStock} ${row.unit}` },
    { key: 'reorderLevel', label: 'Reorder Level', render: (row: LowStockItem) => row.reorderLevel },
  ];

  const expiringColumns = [
    { key: 'productName', label: 'Product', render: (row: ExpiringItem) => row.productName },
    { key: 'batchNumber', label: 'Batch', render: (row: ExpiringItem) => row.batchNumber },
    { key: 'expiryDate', label: 'Expiry Date', render: (row: ExpiringItem) => formatDate(row.expiryDate) },
    { key: 'quantity', label: 'Qty', render: (row: ExpiringItem) => row.quantity },
  ];

  return (
    <div className="reports-page__content">
      <div className="reports-page__summary-cards">
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Total Products</span><span className="reports-page__stat-value">{report.stats.totalProducts}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Low Stock</span><span className="reports-page__stat-value reports-page__stat-value--danger">{report.stats.lowStockCount}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Out of Stock</span><span className="reports-page__stat-value reports-page__stat-value--danger">{report.stats.outOfStockCount}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Stock Value</span><span className="reports-page__stat-value">{formatCurrency(report.stats.totalStockValue)}</span></div></CardBody></Card>
      </div>
      <Card>
        <CardHeader><h2 className="reports-page__section-title">Low Stock Items</h2></CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={lowStockColumns as never}
            data={report.lowStockItems as unknown as Record<string, unknown>[]}
            loading={false}
            emptyMessage="No low stock items"
            rowKey={(row) => (row as unknown as LowStockItem).productId}
          />
        </CardBody>
      </Card>
      <Card>
        <CardHeader><h2 className="reports-page__section-title">Expiring Items</h2></CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={expiringColumns as never}
            data={report.expiringItems as unknown as Record<string, unknown>[]}
            loading={false}
            emptyMessage="No expiring items"
            rowKey={(row) => (row as unknown as ExpiringItem).productId}
          />
        </CardBody>
      </Card>
    </div>
  );
}

/* ── GST Tab ── */

function GstTab({ startDate, endDate }: { startDate: string; endDate: string }) {
  const { data: res, isLoading, error } = useGetGstReportQuery({ startDate, endDate });
  const report = res?.data;

  if (isLoading) return <div className="reports-page__spinner"><Spinner size="lg" /></div>;
  if (error) return <Alert type="error">Failed to load GST report.</Alert>;
  if (!report) return null;

  const columns = [
    { key: 'hsnCode', label: 'HSN Code', render: (row: HsnBreakdown) => row.hsnCode },
    { key: 'taxableAmount', label: 'Taxable Amount', render: (row: HsnBreakdown) => formatCurrency(row.taxableAmount) },
    { key: 'cgst', label: 'CGST', render: (row: HsnBreakdown) => formatCurrency(row.cgst) },
    { key: 'sgst', label: 'SGST', render: (row: HsnBreakdown) => formatCurrency(row.sgst) },
    { key: 'igst', label: 'IGST', render: (row: HsnBreakdown) => formatCurrency(row.igst) },
    { key: 'totalTax', label: 'Total Tax', render: (row: HsnBreakdown) => formatCurrency(row.totalTax) },
  ];

  return (
    <div className="reports-page__content">
      <div className="reports-page__summary-cards">
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Taxable Amount</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalTaxableAmount)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">CGST</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalCgst)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">SGST</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalSgst)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Total Tax</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalTax)}</span></div></CardBody></Card>
      </div>
      <Card>
        <CardHeader><h2 className="reports-page__section-title">HSN Breakdown</h2></CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={report.hsnBreakdown as unknown as Record<string, unknown>[]}
            loading={false}
            emptyMessage="No GST data"
            rowKey={(_row, i) => i}
          />
        </CardBody>
      </Card>
    </div>
  );
}

/* ── Profit Tab ── */

function ProfitTab({ startDate, endDate }: { startDate: string; endDate: string }) {
  const { data: res, isLoading, error } = useGetProfitReportQuery({ startDate, endDate });
  const report = res?.data;

  if (isLoading) return <div className="reports-page__spinner"><Spinner size="lg" /></div>;
  if (error) return <Alert type="error">Failed to load profit report.</Alert>;
  if (!report) return null;

  const columns = [
    { key: 'productName', label: 'Product', render: (row: TopProduct) => row.productName },
    { key: 'quantitySold', label: 'Qty Sold', render: (row: TopProduct) => row.quantitySold },
    { key: 'revenue', label: 'Revenue', render: (row: TopProduct) => formatCurrency(row.revenue) },
    { key: 'profit', label: 'Profit', render: (row: TopProduct) => formatCurrency(row.profit) },
  ];

  return (
    <div className="reports-page__content">
      <div className="reports-page__summary-cards">
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Revenue</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalRevenue)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Cost</span><span className="reports-page__stat-value">{formatCurrency(report.summary.totalCost)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Gross Profit</span><span className="reports-page__stat-value reports-page__stat-value--success">{formatCurrency(report.summary.grossProfit)}</span></div></CardBody></Card>
        <Card><CardBody><div className="reports-page__stat"><span className="reports-page__stat-label">Margin</span><span className="reports-page__stat-value">{report.summary.profitMargin.toFixed(1)}%</span></div></CardBody></Card>
      </div>
      <Card>
        <CardHeader><h2 className="reports-page__section-title">Top Products</h2></CardHeader>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={report.topProducts as unknown as Record<string, unknown>[]}
            loading={false}
            emptyMessage="No data"
            rowKey={(row) => (row as unknown as TopProduct).productId}
          />
        </CardBody>
      </Card>
    </div>
  );
}

/* ── Audit Tab ── */

function AuditTab() {
  const [page, setPage] = useState(0);
  const { data: res, isLoading, error } = useGetAuditReportQuery({ page, size: 20 });

  const entries = res?.data?.content ?? [];
  const totalPages = res?.data?.totalPages ?? 0;

  if (error) return <Alert type="error">Failed to load audit log.</Alert>;

  const columns = [
    { key: 'action', label: 'Action', render: (row: AuditEntry) => <Badge variant="primary">{row.action}</Badge> },
    { key: 'entityType', label: 'Entity', render: (row: AuditEntry) => row.entityType },
    { key: 'entityId', label: 'ID', render: (row: AuditEntry) => row.entityId },
    { key: 'userName', label: 'User', render: (row: AuditEntry) => row.userName },
    { key: 'details', label: 'Details', render: (row: AuditEntry) => row.details },
    { key: 'createdAt', label: 'Date', render: (row: AuditEntry) => formatDate(row.createdAt) },
  ];

  return (
    <div className="reports-page__content">
      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={entries as unknown as Record<string, unknown>[]}
            loading={isLoading}
            emptyMessage="No audit entries"
            rowKey={(row) => (row as unknown as AuditEntry).id}
          />
          <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
        </CardBody>
      </Card>
    </div>
  );
}
