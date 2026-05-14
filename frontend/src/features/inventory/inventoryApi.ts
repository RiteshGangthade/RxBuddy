import { baseApi } from '../../app/api';
import type { ApiResponse, PageResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface StockItem {
  id: number;
  productId: number;
  productName: string;
  barcode: string | null;
  quantity: number;
  reorderLevel: number;
  unit: string;
  updatedAt: string;
}

export interface StockMovement {
  id: number;
  productId: number;
  productName: string;
  movementType: 'IN' | 'OUT' | 'ADJUSTMENT';
  quantity: number;
  referenceType: string;
  referenceId: number | null;
  reason: string | null;
  createdBy: string | null;
  createdAt: string;
}

export interface AdjustStockRequest {
  productId: number;
  quantity: number;
  movementType: 'IN' | 'OUT' | 'ADJUSTMENT';
  reason: string;
}

interface GetStockParams {
  page: number;
  size: number;
  search?: string;
  lowStockOnly?: boolean;
}

interface GetMovementsParams {
  page: number;
  size: number;
  productId?: number;
  movementType?: string;
}

/* ── API ── */

const inventoryApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getStock: builder.query<ApiResponse<PageResponse<StockItem>>, GetStockParams>({
      query: ({ page, size, search, lowStockOnly }) => {
        const params = new URLSearchParams({ page: String(page), size: String(size) });
        if (search) params.set('search', search);
        if (lowStockOnly) params.set('lowStockOnly', 'true');
        return `/v1/stock?${params.toString()}`;
      },
      providesTags: [{ type: 'Stock', id: 'LIST' }],
    }),

    getStockMovements: builder.query<ApiResponse<PageResponse<StockMovement>>, GetMovementsParams>({
      query: ({ page, size, productId, movementType }) => {
        const params = new URLSearchParams({ page: String(page), size: String(size) });
        if (productId) params.set('productId', String(productId));
        if (movementType) params.set('movementType', movementType);
        return `/v1/stock/movements?${params.toString()}`;
      },
      providesTags: [{ type: 'Stock', id: 'MOVEMENTS' }],
    }),

    adjustStock: builder.mutation<ApiResponse<void>, AdjustStockRequest>({
      query: (body) => ({ url: '/v1/stock/adjust', method: 'POST', body }),
      invalidatesTags: [
        { type: 'Stock', id: 'LIST' },
        { type: 'Stock', id: 'MOVEMENTS' },
        { type: 'Product', id: 'LIST' },
      ],
    }),
  }),
});

export const {
  useGetStockQuery,
  useGetStockMovementsQuery,
  useAdjustStockMutation,
} = inventoryApi;
