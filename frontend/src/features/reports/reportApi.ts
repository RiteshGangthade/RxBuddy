import { baseApi } from '../../app/api';
import type { ApiResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface SalesSummary {
  totalSales: number;
  totalOrders: number;
  averageOrderValue: number;
  totalDiscount: number;
}

export interface DailySales {
  date: string;
  sales: number;
  orders: number;
  discount: number;
}

export interface SalesReport {
  summary: SalesSummary;
  dailyBreakdown: DailySales[];
}

export interface InventoryStats {
  totalProducts: number;
  lowStockCount: number;
  outOfStockCount: number;
  expiringCount: number;
  totalStockValue: number;
}

export interface LowStockItem {
  productId: number;
  productName: string;
  currentStock: number;
  reorderLevel: number;
  unit: string;
}

export interface ExpiringItem {
  productId: number;
  productName: string;
  batchNumber: string;
  expiryDate: string;
  quantity: number;
}

export interface InventoryReport {
  stats: InventoryStats;
  lowStockItems: LowStockItem[];
  expiringItems: ExpiringItem[];
}

export interface GstSummary {
  totalTaxableAmount: number;
  totalCgst: number;
  totalSgst: number;
  totalIgst: number;
  totalTax: number;
}

export interface HsnBreakdown {
  hsnCode: string;
  taxableAmount: number;
  cgst: number;
  sgst: number;
  igst: number;
  totalTax: number;
}

export interface GstReport {
  summary: GstSummary;
  hsnBreakdown: HsnBreakdown[];
}

export interface ProfitSummary {
  totalRevenue: number;
  totalCost: number;
  grossProfit: number;
  profitMargin: number;
}

export interface TopProduct {
  productId: number;
  productName: string;
  quantitySold: number;
  revenue: number;
  profit: number;
}

export interface ProfitReport {
  summary: ProfitSummary;
  topProducts: TopProduct[];
}

export interface AuditEntry {
  id: number;
  action: string;
  entityType: string;
  entityId: number;
  userName: string;
  details: string;
  createdAt: string;
}

interface DateRangeParams {
  startDate: string;
  endDate: string;
}

interface AuditParams {
  page: number;
  size: number;
}

/* ── API ── */

const reportApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getSalesReport: builder.query<ApiResponse<SalesReport>, DateRangeParams>({
      query: ({ startDate, endDate }) =>
        `/v1/reports/sales?startDate=${startDate}&endDate=${endDate}`,
      providesTags: [{ type: 'Report', id: 'SALES' }],
    }),

    getInventoryReport: builder.query<ApiResponse<InventoryReport>, void>({
      query: () => '/v1/reports/inventory',
      providesTags: [{ type: 'Report', id: 'INVENTORY' }],
    }),

    getGstReport: builder.query<ApiResponse<GstReport>, DateRangeParams>({
      query: ({ startDate, endDate }) =>
        `/v1/reports/gst?startDate=${startDate}&endDate=${endDate}`,
      providesTags: [{ type: 'Report', id: 'GST' }],
    }),

    getProfitReport: builder.query<ApiResponse<ProfitReport>, DateRangeParams>({
      query: ({ startDate, endDate }) =>
        `/v1/reports/profit?startDate=${startDate}&endDate=${endDate}`,
      providesTags: [{ type: 'Report', id: 'PROFIT' }],
    }),

    getAuditReport: builder.query<ApiResponse<{ content: AuditEntry[]; totalPages: number }>, AuditParams>({
      query: ({ page, size }) => `/v1/reports/audit?page=${page}&size=${size}`,
      providesTags: [{ type: 'Report', id: 'AUDIT' }],
    }),
  }),
});

export const {
  useGetSalesReportQuery,
  useGetInventoryReportQuery,
  useGetGstReportQuery,
  useGetProfitReportQuery,
  useGetAuditReportQuery,
} = reportApi;
