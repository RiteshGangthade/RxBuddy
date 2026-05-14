import { baseApi } from '../../../app/api';
import type { ApiResponse, PageResponse } from '../../../shared/types/api.types';

/* ── Types ── */

export interface ProductPrice {
  id: number;
  priceType: 'MRP' | 'RETAIL' | 'WHOLESALE' | 'PURCHASE';
  price: number;
}

export interface Product {
  id: number;
  name: string;
  genericName: string | null;
  manufacturer: string | null;
  sku: string | null;
  barcode: string | null;
  hsnCode: string | null;
  drugSchedule: string | null;
  categoryId: number | null;
  categoryName: string | null;
  unit: string;
  description: string | null;
  reorderLevel: number;
  storageCondition: string | null;
  active: boolean;
  prices: ProductPrice[];
  currentStock: number;
  createdAt: string;
}

export interface CreateProductRequest {
  name: string;
  genericName?: string;
  manufacturer?: string;
  sku?: string;
  barcode?: string;
  hsnCode?: string;
  drugSchedule?: string;
  categoryId?: number;
  unit: string;
  description?: string;
  reorderLevel?: number;
  storageCondition?: string;
  prices: { priceType: string; price: number }[];
}

export interface UpdateProductRequest extends Partial<CreateProductRequest> {}

interface GetProductsParams {
  page: number;
  size: number;
  search?: string;
  drugSchedule?: string;
}

interface GetLowStockParams {}

/* ── API ── */

const productApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getProducts: builder.query<ApiResponse<PageResponse<Product>>, GetProductsParams>({
      query: ({ page, size, search, drugSchedule }) => {
        const params = new URLSearchParams({ page: String(page), size: String(size) });
        if (search) params.set('search', search);
        if (drugSchedule) params.set('drugSchedule', drugSchedule);
        return `/v1/products?${params.toString()}`;
      },
      providesTags: (result) =>
        result?.data?.content
          ? [
              ...result.data.content.map(({ id }) => ({ type: 'Product' as const, id })),
              { type: 'Product', id: 'LIST' },
            ]
          : [{ type: 'Product', id: 'LIST' }],
    }),

    getProductById: builder.query<ApiResponse<Product>, number>({
      query: (id) => `/v1/products/${id}`,
      providesTags: (_r, _e, id) => [{ type: 'Product', id }],
    }),

    getProductByBarcode: builder.query<ApiResponse<Product>, string>({
      query: (barcode) => `/v1/products/by-barcode?barcode=${barcode}`,
    }),

    createProduct: builder.mutation<ApiResponse<Product>, CreateProductRequest>({
      query: (body) => ({ url: '/v1/products', method: 'POST', body }),
      invalidatesTags: [{ type: 'Product', id: 'LIST' }],
    }),

    updateProduct: builder.mutation<ApiResponse<Product>, { id: number; data: UpdateProductRequest }>({
      query: ({ id, data }) => ({ url: `/v1/products/${id}`, method: 'PUT', body: data }),
      invalidatesTags: (_r, _e, { id }) => [
        { type: 'Product', id },
        { type: 'Product', id: 'LIST' },
      ],
    }),

    deleteProduct: builder.mutation<ApiResponse<void>, number>({
      query: (id) => ({ url: `/v1/products/${id}`, method: 'DELETE' }),
      invalidatesTags: [{ type: 'Product', id: 'LIST' }],
    }),

    getLowStock: builder.query<ApiResponse<Product[]>, GetLowStockParams>({
      query: () => `/v1/products/low-stock`,
      providesTags: [{ type: 'Stock', id: 'LOW' }],
    }),

    searchProducts: builder.query<ApiResponse<PageResponse<Product>>, string>({
      query: (term) => `/v1/products?search=${encodeURIComponent(term)}&size=20`,
    }),
  }),
});

export const {
  useGetProductsQuery,
  useGetProductByIdQuery,
  useGetProductByBarcodeQuery,
  useCreateProductMutation,
  useUpdateProductMutation,
  useDeleteProductMutation,
  useGetLowStockQuery,
  useLazySearchProductsQuery,
} = productApi;
